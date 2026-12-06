package com.rinconsur.gestion_notificaciones.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.rinconsur.gestion_notificaciones.dto.EnviarMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.ResponderMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.SolicitudClaveRequest;
import com.rinconsur.gestion_notificaciones.exception.RecursoNoEncontradoException;
import com.rinconsur.gestion_notificaciones.model.Mensaje;
import com.rinconsur.gestion_notificaciones.repository.MensajeRepository;

@ExtendWith(MockitoExtension.class)
class MensajeServiceTest {

    @Mock
    private MensajeRepository repo;
    @InjectMocks
    private MensajeService service;

    @Test
    void enviarGuardaElMensajeYLoDejaSinLeerEnLaBandejaDeAdmin() {
        when(repo.save(any())).thenAnswer(i -> {
            Mensaje m = i.getArgument(0);
            if (m.getId() == null) {
                m.setId(1L);
            }
            return m;
        });

        Mensaje m = service.enviar(solicitud(4L, "Cambio de turno", "Necesito cambiar mi turno del jueves"));

        assertEquals(1L, m.getIdConversacion());
        assertFalse(m.isLeido());
        assertFalse(m.isDeAdministrador());
        assertNull(m.getIdDestinatario());
        assertEquals("mati@gmail.com", m.getCorreoRemitente());
    }

    @Test
    void enviarRechazaDatosInvalidos() {
        assertThrows(IllegalArgumentException.class, () -> service.enviar(solicitud(null, "Asunto valido", "Mensaje valido")));
        assertThrows(IllegalArgumentException.class, () -> service.enviar(solicitud(4L, "Hi", "Mensaje valido")));
        assertThrows(IllegalArgumentException.class, () -> service.enviar(solicitud(4L, "Asunto valido", "Hola")));
        assertThrows(IllegalArgumentException.class, () -> service.enviar(solicitud(4L, "Asunto valido", "a".repeat(1001))));
        verify(repo, never()).save(any());
    }

    @Test
    void consultasDeAdminYUsuarioDevuelvenListasYContadores() {
        when(repo.findByIdDestinatarioIsNullOrderByFechaDescIdDesc()).thenReturn(List.of(new Mensaje()));
        when(repo.countByIdDestinatarioIsNullAndLeidoFalse()).thenReturn(3L);
        when(repo.conversacionesDeUsuario(4L)).thenReturn(List.of(new Mensaje(), new Mensaje()));
        when(repo.countByIdDestinatarioAndLeidoFalse(4L)).thenReturn(1L);

        assertEquals(1, service.bandejaAdmin("ADMIN").size());
        assertEquals(3L, service.noLeidosAdmin("admin"));
        assertEquals(2, service.delUsuario(4L).size());
        assertEquals(1L, service.noLeidosUsuario(4L));
        assertThrows(IllegalArgumentException.class, () -> service.bandejaAdmin("OBSERVADOR"));
        assertThrows(IllegalArgumentException.class, () -> service.noLeidosAdmin(null));
    }

    @Test
    void responderCreaLaRespuestaYMarcaComoLeidoElMensajeOriginal() {
        Mensaje original = mensajeDeUsuario(5L, 4L);
        original.setUrgente(true);
        when(repo.findById(5L)).thenReturn(Optional.of(original));
        when(repo.findByIdConversacionAndIdDestinatarioIsNullAndLeidoFalse(5L)).thenReturn(List.of(original));
        when(repo.save(any())).thenAnswer(i -> {
            Mensaje m = i.getArgument(0);
            if (m.getId() == null) m.setId(6L);
            return m;
        });

        Mensaje respuesta = service.responder(5L, respuestaAdmin("ADMIN", "Listo, turno cambiado"));

        assertTrue(respuesta.isDeAdministrador());
        assertEquals(4L, respuesta.getIdDestinatario());
        assertEquals(5L, respuesta.getIdConversacion());
        assertEquals("Re: Cambio de turno", respuesta.getAsunto());
        assertTrue(original.isLeido());
        assertTrue(original.isResuelta());
        assertNotNull(original.getFechaLectura());
    }

    @Test
    void responderRechazaARolesNoAdminYMensajesQueNoSonDeColaboradores() {
        Mensaje original = mensajeDeUsuario(5L, 4L);
        Mensaje deAdmin = mensajeDeUsuario(7L, 1L);
        deAdmin.setDeAdministrador(true);
        deAdmin.setIdDestinatario(4L);
        when(repo.findById(5L)).thenReturn(Optional.of(original));
        when(repo.findById(7L)).thenReturn(Optional.of(deAdmin));
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.responder(5L, respuestaAdmin("OBSERVADOR", "Hola, listo")));
        assertThrows(IllegalArgumentException.class, () -> service.responder(7L, respuestaAdmin("ADMIN", "Hola, listo")));
        assertThrows(IllegalArgumentException.class, () -> service.responder(5L, respuestaAdmin("ADMIN", "a")));
        assertThrows(RecursoNoEncontradoException.class, () -> service.responder(99L, respuestaAdmin("ADMIN", "Hola, listo")));
        verify(repo, never()).save(any());
    }

    @Test
    void marcarLeidoRespetaQuienPuedeHacerlo() {
        Mensaje paraAdmin = mensajeDeUsuario(5L, 4L);
        Mensaje paraUsuario = mensajeDeUsuario(8L, 1L);
        paraUsuario.setDeAdministrador(true);
        paraUsuario.setIdDestinatario(4L);
        when(repo.findById(5L)).thenReturn(Optional.of(paraAdmin));
        when(repo.findById(8L)).thenReturn(Optional.of(paraUsuario));
        when(repo.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThrows(IllegalArgumentException.class, () -> service.marcarLeido(5L, 4L, "OBSERVADOR"));
        assertTrue(service.marcarLeido(5L, 1L, "ADMIN").isLeido());
        assertThrows(IllegalArgumentException.class, () -> service.marcarLeido(8L, 2L, "OBSERVADOR"));
        assertTrue(service.marcarLeido(8L, 4L, "OBSERVADOR").isLeido());
    }

    private EnviarMensajeRequest solicitud(Long id, String asunto, String contenido) {
        EnviarMensajeRequest r = new EnviarMensajeRequest();
        r.setIdRemitente(id);
        r.setNombreRemitente("Matías Olavarría");
        r.setCorreoRemitente("Mati@Gmail.com");
        r.setAsunto(asunto);
        r.setContenido(contenido);
        return r;
    }

    private ResponderMensajeRequest respuestaAdmin(String rol, String contenido) {
        ResponderMensajeRequest r = new ResponderMensajeRequest();
        r.setIdAdmin(1L);
        r.setNombreAdmin("Daniela Gonzales");
        r.setCorreoAdmin("rvaldes.4419@gmail.com");
        r.setContenido(contenido);
        r.setRolSolicitante(rol);
        return r;
    }

    private Mensaje mensajeDeUsuario(Long id, Long idRemitente) {
        Mensaje m = new Mensaje();
        m.setId(id);
        m.setIdConversacion(id);
        m.setIdRemitente(idRemitente);
        m.setNombreRemitente("Matías Olavarría");
        m.setCorreoRemitente("mati@gmail.com");
        m.setAsunto("Cambio de turno");
        m.setContenido("Necesito cambiar mi turno del jueves");
        m.setFecha(LocalDateTime.now());
        return m;
    }

    private SolicitudClaveRequest solicitud() {
        SolicitudClaveRequest r = new SolicitudClaveRequest();
        r.setIdUsuario(7L);
        r.setNombre("Ana Perez");
        r.setCorreo("Ana@Gmail.com");
        return r;
    }

    @Test
    void solicitarClaveCreaMensajeUrgenteParaLaBandejaDeAdmin() {
        when(repo.existsByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse("ana@gmail.com")).thenReturn(false);
        when(repo.save(any())).thenAnswer(i -> {
            Mensaje m = i.getArgument(0);
            if (m.getId() == null) {
                m.setId(3L);
            }
            return m;
        });

        Mensaje m = service.solicitarClave(solicitud());

        assertTrue(m.isUrgente());
        assertFalse(m.isResuelta());
        assertNull(m.getIdDestinatario());
        assertEquals(3L, m.getIdConversacion());
        assertTrue(m.getContenido().contains("Ana Perez"));
        assertTrue(m.getContenido().contains("ana@gmail.com"));
    }

    @Test
    void solicitarClaveRepetidaPendienteLanzaError() {
        when(repo.existsByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse("ana@gmail.com")).thenReturn(true);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.solicitarClave(solicitud()));

        assertEquals("Ya enviaste una solicitud de clave temporal. Espera a que el administrador te responda.", ex.getMessage());
        verify(repo, never()).save(any());
    }

    @Test
    void solicitarClaveSinCorreoLanzaError() {
        SolicitudClaveRequest r = solicitud();
        r.setCorreo(" ");

        assertThrows(IllegalArgumentException.class, () -> service.solicitarClave(r));
    }

    @Test
    void resolverSolicitudesMarcaLasPendientesComoResueltas() {
        Mensaje pendiente = new Mensaje();
        pendiente.setUrgente(true);
        when(repo.findByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse("ana@gmail.com")).thenReturn(List.of(pendiente));

        int cantidad = service.resolverSolicitudesClave("ana@gmail.com");

        assertEquals(1, cantidad);
        assertTrue(pendiente.isResuelta());
    }
}
