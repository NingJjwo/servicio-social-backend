package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.MensajeChat;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MensajeChatRepository extends JpaRepository<MensajeChat, UUID> {
    List<MensajeChat> findBySala_IdOrderByFechaCreacionAsc(UUID salaId);
    
    @Modifying
    @Query("UPDATE MensajeChat m SET m.leido = true WHERE m.sala.id = :salaId AND m.enviadoPorId != :usuarioId")
    void marcarMensajesComoLeidos(@Param("salaId") UUID salaId, @Param("usuarioId") UUID usuarioId);
}
