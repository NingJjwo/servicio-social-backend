package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Usuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByCorreo(String correo);
    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    @EntityGraph(attributePaths = {"entidadEducativa", "entidadSs", "grado"})
    List<Usuario> findByActivo(Boolean activo);

    @EntityGraph(attributePaths = {"entidadEducativa", "entidadSs", "grado"})
    List<Usuario> findByEntidadEducativa_IdAndGradoIsNotNull(UUID entidadId);

    @EntityGraph(attributePaths = {"entidadEducativa", "entidadSs", "grado"})
    List<Usuario> findByEntidadSs_Id(UUID entidadId);

    @EntityGraph(attributePaths = {"entidadEducativa", "entidadSs", "grado"})
    List<Usuario> findByEntidadEducativa_Id(UUID entidadId);

    boolean existsByCorreo(String correo);
    boolean existsByIdentificacion(String identificacion);
    boolean existsByTipoIdentificacion_Id(UUID tipoIdentificacionId);
}
