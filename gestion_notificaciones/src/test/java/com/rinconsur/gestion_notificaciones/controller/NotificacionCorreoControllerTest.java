package com.rinconsur.gestion_notificaciones.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.rinconsur.gestion_notificaciones.dto.EnviarMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.ResponderMensajeRequest;
import com.rinconsur.gestion_notificaciones.dto.SolicitudClaveRequest;
import com.rinconsur.gestion_notificaciones.model.Mensaje;
import com.rinconsur.gestion_notificaciones.service.MensajeService;

@ExtendWith(MockitoExtension.class)
class MensajeControllerTest {

    @Mock
    private MensajeService service;
    @InjectMocks
    private MensajeController controller;

    @Test
    void enviarYResponderDevuelven200ConElMensaje() {
        Mensaje m = new Mensaje();
        m.setId(1L);
        when(service.enviar(any())).thenReturn(m);
        when(service.responder(any(), any())).thenReturn(m);

        assertEquals(200, controller.enviar(new EnviarMensajeRequest()).getStatusCode().value());
        assertEquals(1L, controller.responder(1L, new ResponderMensajeRequest()).getBody().getId());
    }

    @Test
    void consultasDevuelvenListasYContadores() {
        when(service.bandejaAdmin("ADMIN")).thenReturn(List.of(new Mensaje()));
        when(service.noLeidosAdmin("ADMIN")).thenReturn(2L);
        when(service.delUsuario(4L)).thenReturn(List.of(new Mensaje(), new Mensaje()));
        when(service.noLeidosUsuario(4L)).thenReturn(1L);
        when(service.marcarLeido(1L, 4L, "OBSERVADOR")).thenReturn(new Mensaje());

        assertEquals(1, controller.bandejaAdmin("ADMIN").getBody().size());
        assertEquals(2L, controller.noLeidosAdmin("ADMIN").getBody().get("cantidad"));
        assertEquals(2, controller.delUsuario(4L).getBody().size());
        assertEquals(1L, controller.noLeidosUsuario(4L).getBody().get("cantidad"));
        assertEquals(200, controller.marcarLeido(1L, 4L, "OBSERVADOR").getStatusCode().value());
    }

    @Test
    void solicitarYResolverClaveDevuelven200() {
        Mensaje m = new Mensaje();
        m.setUrgente(true);
        when(service.solicitarClave(any())).thenReturn(m);
        when(service.resolverSolicitudesClave("ana@gmail.com")).thenReturn(1);

        assertTrue(controller.solicitarClave(new SolicitudClaveRequest()).getBody().isUrgente());
        assertEquals(1, controller.resolverSolicitudes("ana@gmail.com").getBody().get("resueltas"));
    }
}
