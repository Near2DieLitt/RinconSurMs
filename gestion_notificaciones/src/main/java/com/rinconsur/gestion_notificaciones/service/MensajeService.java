package com.rinconsur.gestion_notificaciones.service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.stereotype.Service;

import com.rinconsur.gestion_notificaciones.dto.EnviarMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.ResponderMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.SolicitudClaveRequest;
import com.rinconsur.gestion_notificaciones.exception.RecursoNoEncontradoException;
import com.rinconsur.gestion_notificaciones.model.Mensaje;
import com.rinconsur.gestion_notificaciones.repository.MensajeRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MensajeService {

    private static final ZoneId ZONA_CHILE = ZoneId.of("America/Santiago");
    private final MensajeRepository repo;

    public Mensaje enviar(EnviarMensajeRequest r) {
        if (r.getIdRemitente() == null) {
            throw new IllegalArgumentException("Falta el remitente del mensaje.");
        }
        String nombre = limpiar(r.getNombreRemitente());
        String correo = limpiar(r.getCorreoRemitente());
        if (nombre.isEmpty() || correo.isEmpty()) {
            throw new IllegalArgumentException("Faltan el nombre y el correo del remitente.");
        }
        String asunto = limpiar(r.getAsunto());
        String contenido = limpiar(r.getContenido());
        if (asunto.length() < 3 || asunto.length() > 100) {
            throw new IllegalArgumentException("El asunto debe tener entre 3 y 100 caracteres.");
        }
        if (contenido.length() < 5 || contenido.length() > 1000) {
            throw new IllegalArgumentException("El mensaje debe tener entre 5 y 1000 caracteres.");
        }

        Mensaje m = new Mensaje();
        m.setIdRemitente(r.getIdRemitente());
        m.setNombreRemitente(nombre);
        m.setCorreoRemitente(correo.toLowerCase());
        m.setDeAdministrador(false);
        m.setIdDestinatario(null);
        m.setAsunto(asunto);
        m.setContenido(contenido);
        m.setFecha(LocalDateTime.now(ZONA_CHILE));
        Mensaje guardado = repo.save(m);
        guardado.setIdConversacion(guardado.getId());
        return repo.save(guardado);
    }

    public Mensaje solicitarClave(SolicitudClaveRequest r) {
        if (r.getIdUsuario() == null) {
            throw new IllegalArgumentException("Falta el usuario que solicita la clave.");
        }
        String nombre = limpiar(r.getNombre());
        String correo = limpiar(r.getCorreo()).toLowerCase();
        if (nombre.isEmpty() || correo.isEmpty()) {
            throw new IllegalArgumentException("Faltan el nombre y el correo del usuario.");
        }
        if (repo.existsByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse(correo)) {
            throw new IllegalArgumentException("Ya enviaste una solicitud de clave temporal. Espera a que el administrador te responda.");
        }
        Mensaje m = new Mensaje();
        m.setIdRemitente(r.getIdUsuario());
        m.setNombreRemitente(nombre);
        m.setCorreoRemitente(correo);
        m.setDeAdministrador(false);
        m.setIdDestinatario(null);
        m.setAsunto("Solicitud de clave temporal");
        m.setContenido("El usuario " + nombre + ", correo " + correo + ", solicita una clave temporal única.");
        m.setFecha(LocalDateTime.now(ZONA_CHILE));
        m.setUrgente(true);
        Mensaje guardado = repo.save(m);
        guardado.setIdConversacion(guardado.getId());
        return repo.save(guardado);
    }

    public int resolverSolicitudesClave(String correo) {
        List<Mensaje> pendientes = repo.findByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse(limpiar(correo));
        for (Mensaje p : pendientes) {
            p.setResuelta(true);
        }
        repo.saveAll(pendientes);
        return pendientes.size();
    }

    public List<Mensaje> bandejaAdmin(String rolSolicitante) {
        exigirAdmin(rolSolicitante);
        return repo.findByIdDestinatarioIsNullOrderByFechaDescIdDesc();
    }

    public long noLeidosAdmin(String rolSolicitante) {
        exigirAdmin(rolSolicitante);
        return repo.countByIdDestinatarioIsNullAndLeidoFalse();
    }

    public List<Mensaje> delUsuario(Long idUsuario) {
        return repo.conversacionesDeUsuario(idUsuario);
    }

    public long noLeidosUsuario(Long idUsuario) {
        return repo.countByIdDestinatarioAndLeidoFalse(idUsuario);
    }

    public Mensaje marcarLeido(Long id, Long idSolicitante, String rolSolicitante) {
        Mensaje m = buscar(id);
        if (m.getIdDestinatario() == null) {
            exigirAdmin(rolSolicitante);
        } else if (!m.getIdDestinatario().equals(idSolicitante)) {
            throw new IllegalArgumentException("Este mensaje no es tuyo.");
        }
        if (!m.isLeido()) {
            m.setLeido(true);
            m.setFechaLectura(LocalDateTime.now(ZONA_CHILE));
            return repo.save(m);
        }
        return m;
    }

    public Mensaje responder(Long id, ResponderMensajeRequest r) {
        exigirAdmin(r.getRolSolicitante());
        Mensaje original = buscar(id);
        if (original.isDeAdministrador() || original.getIdDestinatario() != null) {
            throw new IllegalArgumentException("Solo se puede responder a mensajes enviados por colaboradores.");
        }
        if (r.getIdAdmin() == null || limpiar(r.getNombreAdmin()).isEmpty() || limpiar(r.getCorreoAdmin()).isEmpty()) {
            throw new IllegalArgumentException("Faltan los datos del administrador.");
        }
        String contenido = limpiar(r.getContenido());
        if (contenido.length() < 2 || contenido.length() > 1000) {
            throw new IllegalArgumentException("La respuesta debe tener entre 2 y 1000 caracteres.");
        }

        Long conversacion = original.getIdConversacion() != null ? original.getIdConversacion() : original.getId();
        String asunto = "Re: " + original.getAsunto();
        if (asunto.length() > 100) {
            asunto = asunto.substring(0, 100);
        }

        Mensaje respuesta = new Mensaje();
        respuesta.setIdConversacion(conversacion);
        respuesta.setIdRemitente(r.getIdAdmin());
        respuesta.setNombreRemitente(limpiar(r.getNombreAdmin()));
        respuesta.setCorreoRemitente(limpiar(r.getCorreoAdmin()).toLowerCase());
        respuesta.setDeAdministrador(true);
        respuesta.setIdDestinatario(original.getIdRemitente());
        respuesta.setAsunto(asunto);
        respuesta.setContenido(contenido);
        respuesta.setFecha(LocalDateTime.now(ZONA_CHILE));
        Mensaje guardada = repo.save(respuesta);

        LocalDateTime ahora = LocalDateTime.now(ZONA_CHILE);
        List<Mensaje> pendientes = repo.findByIdConversacionAndIdDestinatarioIsNullAndLeidoFalse(conversacion);
        for (Mensaje p : pendientes) {
            p.setLeido(true);
            p.setFechaLectura(ahora);
        }
        repo.saveAll(pendientes);
        if (original.isUrgente() && !original.isResuelta()) {
            original.setResuelta(true);
            repo.save(original);
        }
        return guardada;
    }

    private Mensaje buscar(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el mensaje con ID " + id));
    }

    private void exigirAdmin(String rol) {
        if (rol == null || !"ADMIN".equalsIgnoreCase(rol.trim())) {
            throw new IllegalArgumentException("Solo un administrador puede acceder a la bandeja de mensajes.");
        }
    }

    private String limpiar(String s) {
        return s == null ? "" : s.trim();
    }
}
