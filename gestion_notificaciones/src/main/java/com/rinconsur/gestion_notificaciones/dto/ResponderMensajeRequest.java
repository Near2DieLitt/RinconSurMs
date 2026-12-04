package com.rinconsur.gestion_notificaciones.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ResponderMensajeRequest {
    private Long idAdmin;
    private String nombreAdmin;
    private String correoAdmin;
    private String contenido;
    private String rolSolicitante;
}
