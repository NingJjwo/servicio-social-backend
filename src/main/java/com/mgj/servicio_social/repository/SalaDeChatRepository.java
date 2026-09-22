package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.SalaDeChat;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SalaDeChatRepository extends JpaRepository<SalaDeChat, UUID> {
    List<SalaDeChat> findByEstudiante_Id(UUID estudianteId);
    List<SalaDeChat> findByEntidad_Id(UUID entidadId);
    Optional<SalaDeChat> findByEstudiante_IdAndEntidad_Id(UUID estudianteId, UUID entidadId);
    boolean existsByEstudiante_IdAndEntidad_Id(UUID estudianteId, UUID entidadId);
}
