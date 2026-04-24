package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByCorreo(String correo);
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    List<Usuario> findByActivo(Boolean activo);

    List<Usuario> findByEntidadEducativa_Id(UUID entidadId);

    List<Usuario> findByEntidadEducativa_IdAndGradoIsNotNull(UUID entidadId);

    List<Usuario> findByEntidadSs_Id(UUID entidadId);

    boolean existsByCorreo(String correo);
    boolean existsByIdentificacion(String identificacion);
}
