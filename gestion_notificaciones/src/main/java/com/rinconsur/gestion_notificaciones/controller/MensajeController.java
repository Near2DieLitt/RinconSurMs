package com.rinconsur.gestion_notificaciones.controller;

import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.rinconsur.gestion_notificaciones.dto.EnviarMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.ResponderMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.SolicitudClaveRequest;
import com.rinconsur.gestion_notificaciones.model.Mensaje;
import com.rinconsur.gestion_notificaciones.service.MensajeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@Tag(name = "Mensajes", description = "Mensajería interna entre colaboradores y administración")
@RequestMapping("/api/notificaciones/mensajes")
@CrossOrigin(origins = "*")
public class MensajeController {

    private final MensajeService service;

    @Operation(summary = "Enviar un mensaje a la administración")
    @PostMapping
    public ResponseEntity<Mensaje> enviar(@RequestBody EnviarMensajeRequest body) {
        return ResponseEntity.ok(service.enviar(body));
    }

    @Operation(summary = "Solicitar clave temporal al administrador (mensaje automático destacado)")
    @PostMapping("/solicitud-clave")
    public ResponseEntity<Mensaje> solicitarClave(@RequestBody SolicitudClaveRequest body) {
        return ResponseEntity.ok(service.solicitarClave(body));
    }

    @Operation(summary = "Marcar como resueltas las solicitudes de clave de un correo")
    @PostMapping("/solicitud-clave/resolver")
    public ResponseEntity<Map<String, Integer>> resolverSolicitudes(@RequestParam String correo) {
        return ResponseEntity.ok(Map.of("resueltas", service.resolverSolicitudesClave(correo)));
    }

    @Operation(summary = "Bandeja de entrada del administrador")
    @GetMapping("/admin")
    public ResponseEntity<List<Mensaje>> bandejaAdmin(@RequestParam String rolSolicitante) {
        return ResponseEntity.ok(service.bandejaAdmin(rolSolicitante));
    }

    @Operation(summary = "Cantidad de mensajes sin leer del administrador")
    @GetMapping("/admin/no-leidos")
    public ResponseEntity<Map<String, Long>> noLeidosAdmin(@RequestParam String rolSolicitante) {
        return ResponseEntity.ok(Map.of("cantidad", service.noLeidosAdmin(rolSolicitante)));
    }

    @Operation(summary = "Mensajes enviados y respuestas recibidas de un colaborador")
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<Mensaje>> delUsuario(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(service.delUsuario(idUsuario));
    }

    @Operation(summary = "Cantidad de respuestas sin leer de un colaborador")
    @GetMapping("/usuario/{idUsuario}/no-leidos")
    public ResponseEntity<Map<String, Long>> noLeidosUsuario(@PathVariable Long idUsuario) {
        return ResponseEntity.ok(Map.of("cantidad", service.noLeidosUsuario(idUsuario)));
    }

    @Operation(summary = "Marcar un mensaje como leído")
    @PatchMapping("/{id}/leido")
    public ResponseEntity<Mensaje> marcarLeido(@PathVariable Long id,
                                               @RequestParam Long idSolicitante,
                                               @RequestParam String rolSolicitante) {
        return ResponseEntity.ok(service.marcarLeido(id, idSolicitante, rolSolicitante));
    }

    @Operation(summary = "Responder un mensaje (solo administrador); lo marca como leído")
    @PostMapping("/{id}/responder")
    public ResponseEntity<Mensaje> responder(@PathVariable Long id, @RequestBody ResponderMensajeRequest body) {
        return ResponseEntity.ok(service.responder(id, body));
    }
}
