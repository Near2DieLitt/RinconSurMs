package com.rinconsur.gestion_notificaciones.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import com.rinconsur.gestion_notificaciones.dto.CorreoRequest;
import com.rinconsur.gestion_notificaciones.dto.CorreoResponse;
import com.rinconsur.gestion_notificaciones.service.NotificacionCorreoService;

@ExtendWith(MockitoExtension.class)
class NotificacionCorreoControllerTest {

    @Mock
    private NotificacionCorreoService service;

    @InjectMocks
    private NotificacionCorreoController controller;

    @Test
    void enviarDevuelve200CuandoElCorreoSeEnvia() {
        when(service.enviarCorreo(any())).thenReturn(new CorreoResponse(true, "Enviado"));

        ResponseEntity<CorreoResponse> resp = controller.enviar(new CorreoRequest());

        assertEquals(200, resp.getStatusCode().value());
        assertTrue(resp.getBody().isEnviado());
    }

    @Test
    void enviarDevuelve400SiDatosSonInvalidosY500SiFallaSmtp() {
        doThrow(new IllegalArgumentException("Correo inválido"))
                .when(service).enviarCorreo(any());
        ResponseEntity<CorreoResponse> bad = controller.enviar(new CorreoRequest());
        assertEquals(400, bad.getStatusCode().value());
        assertFalse(bad.getBody().isEnviado());

        doThrow(new RuntimeException("Timeout SMTP"))
                .when(service).enviarCorreo(any());
        ResponseEntity<CorreoResponse> err = controller.enviar(new CorreoRequest());
        assertEquals(500, err.getStatusCode().value());
        assertTrue(err.getBody().getMensaje().contains("Error SMTP"));
    }
}
