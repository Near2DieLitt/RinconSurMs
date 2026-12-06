package com.rinconsur.gestion_notificaciones.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class SolicitudClaveRequest {
    private Long idUsuario;
    private String nombre;
    private String correo;
}
