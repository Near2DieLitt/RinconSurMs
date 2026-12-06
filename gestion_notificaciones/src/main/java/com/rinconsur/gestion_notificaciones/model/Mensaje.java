package com.rinconsur.gestion_notificaciones.model;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "mensajes")
@Data
@NoArgsConstructor
@Schema(description = "Mensaje interno entre un colaborador y la administración")
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Schema(description = "Id del primer mensaje de la conversación")
    private Long idConversacion;

    private Long idRemitente;

    @Column(nullable = false, length = 100)
    private String nombreRemitente;

    @Column(nullable = false, length = 150)
    private String correoRemitente;

    @Schema(description = "false = colaborador hacia administración, true = administrador hacia colaborador")
    private boolean deAdministrador = false;

    @Schema(description = "Id del colaborador destinatario; null significa bandeja de administradores")
    private Long idDestinatario;

    @Column(nullable = false, length = 100)
    private String asunto;

    @Column(nullable = false, length = 1000)
    private String contenido;

    @Column(nullable = false)
    private LocalDateTime fecha;

    private boolean leido = false;

    private LocalDateTime fechaLectura;

    @Schema(description = "true = solicitud automática de clave temporal (se muestra destacada)")
    private boolean urgente = false;

    @Schema(description = "Solo para solicitudes urgentes: true cuando el administrador ya la atendió")
    private boolean resuelta = false;
}
