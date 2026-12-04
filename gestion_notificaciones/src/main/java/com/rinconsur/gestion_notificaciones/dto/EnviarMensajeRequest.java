package com.rinconsur.gestion_notificaciones.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class EnviarMensajeRequest {
    private Long idRemitente;
    private String nombreRemitente;
    private String correoRemitente;
    private String asunto;
    private String contenido;
}
