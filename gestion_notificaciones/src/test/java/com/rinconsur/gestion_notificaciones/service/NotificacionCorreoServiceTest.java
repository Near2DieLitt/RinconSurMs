package com.rinconsur.gestion_notificaciones.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.rinconsur.gestion_notificaciones.dto.CorreoRequest;
import com.rinconsur.gestion_notificaciones.dto.CorreoResponse;

@ExtendWith(MockitoExtension.class)
class NotificacionCorreoServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private NotificacionCorreoService service;

    @Test
    void enviarCorreoClaveTemporalConstruyeMensajeYEnvia() {
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));
        CorreoRequest req = new CorreoRequest("renata@gmail.com", "Clave temporal", "Renata Valdés", "Tmp123!", "CLAVE_TEMPORAL");

        CorreoResponse resp = service.enviarCorreo(req);

        assertTrue(resp.isEnviado());
        assertTrue(resp.getMensaje().contains("renata@gmail.com"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertEquals("Clave temporal", captor.getValue().getSubject());
        assertTrue(captor.getValue().getText().contains("Renata Valdés"));
        assertTrue(captor.getValue().getText().contains("Tmp123!"));
    }

    @Test
    void enviarCorreoRecuperacionUsaAsuntoPorDefectoSiVieneVacio() {
        doNothing().when(mailSender).send(any(SimpleMailMessage.class));
        CorreoRequest req = new CorreoRequest("mati@gmail.com", " ", null, "654321", "RECUPERACION");

        CorreoResponse resp = service.enviarCorreo(req);

        assertTrue(resp.isEnviado());
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        assertEquals("Rincón Sur - Notificación de Seguridad", captor.getValue().getSubject());
        assertTrue(captor.getValue().getText().contains("654321"));
    }

    @Test
    void construirCuerpoSinNombreUsaColaboradorGenerico() {
        CorreoRequest req = new CorreoRequest("ana@gmail.com", null, "", "Clave99!", "CLAVE_TEMPORAL");
        String cuerpo = service.construirCuerpo(req);
        assertTrue(cuerpo.contains("Hola Colaborador/a"));
    }

    @Test
    void enviarCorreoRechazaDestinatarioOClaveInvalidos() {
        assertThrows(IllegalArgumentException.class,
                () -> service.enviarCorreo(new CorreoRequest("sin_arroba", "Asunto", "Ana", "1234", "CLAVE_TEMPORAL")));
        assertThrows(IllegalArgumentException.class,
                () -> service.enviarCorreo(new CorreoRequest(null, "Asunto", "Ana", "1234", "CLAVE_TEMPORAL")));
        assertThrows(IllegalArgumentException.class,
                () -> service.enviarCorreo(new CorreoRequest("ana@gmail.com", "Asunto", "Ana", " ", "CLAVE_TEMPORAL")));
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
