package com.rinconsur.gestion_notificaciones.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.rinconsur.gestion_notificaciones.model.Mensaje;

@Repository
public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    List<Mensaje> findByIdDestinatarioIsNullOrderByFechaDescIdDesc();

    long countByIdDestinatarioIsNullAndLeidoFalse();

    boolean existsByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse(String correo);

    List<Mensaje> findByCorreoRemitenteIgnoreCaseAndUrgenteTrueAndResueltaFalse(String correo);

    long countByIdDestinatarioAndLeidoFalse(Long idDestinatario);

    List<Mensaje> findByIdConversacionAndIdDestinatarioIsNullAndLeidoFalse(Long idConversacion);

    @Query("select m from Mensaje m where (m.idRemitente = :id and m.deAdministrador = false) or m.idDestinatario = :id order by m.fecha desc, m.id desc")
    List<Mensaje> conversacionesDeUsuario(@Param("id") Long id);
}
