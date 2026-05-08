package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioResponseDTO;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findById(UUID id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        return mapToResponseDTO(usuario);
    }

    private UsuarioResponseDTO mapToResponseDTO(Usuario usuario) {
        return new UsuarioResponseDTO(
                usuario.getIdentificacion(),
                usuario.getTipoIdentificacion() != null ? usuario.getTipoIdentificacion().getTipo() : null,
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getDireccion(),
                usuario.getEntidadEducativa() != null ? usuario.getEntidadEducativa().getId() : null,
                usuario.getEntidadEducativa() != null ? usuario.getEntidadEducativa().getNombre() : null,
                usuario.getEntidadSs() != null ? usuario.getEntidadSs().getNombre() : null,
                usuario.getEntidadSs() != null ? usuario.getEntidadSs().getId() : null,
                usuario.getGrado() != null ? usuario.getGrado().getNombre() : null,
                usuario.getActivo());
    }

    @Transactional(readOnly = true)
    public Usuario findByCorreo(String correo) {
        return repository.findByCorreo(correo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correo));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findByCorreoDto(String correo) {
        Usuario usuario = repository.findByCorreo(correo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correo));
        return mapToResponseDTO(usuario);
    }

    @Transactional(readOnly = true)
    public List<Usuario> findByActivo(Boolean activo) {
        return repository.findByActivo(activo);
    }

    @Transactional(readOnly = true)
    public List<Usuario> findByEntidadEducativaId(UUID entidadId) {
        return repository.findByEntidadEducativa_IdAndGradoIsNotNull(entidadId);
    }

    @Transactional(readOnly = true)
    public List<Usuario> findByEntidadSsId(UUID entidadId) {
        return repository.findByEntidadSs_Id(entidadId);
    }

    @Transactional
    public Usuario save(Usuario entity) {
        if (repository.existsByCorreo(entity.getCorreo())) {
            throw new BadRequestException("El correo ya está registrado: " + entity.getCorreo());
        }
        return repository.save(entity);
    }

    @Transactional
    public UsuarioResponseDTO update(UUID id, Usuario entity) {
        Usuario existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        if (entity.getIdentificacion() != null)
            existing.setIdentificacion(entity.getIdentificacion());
        if (entity.getTipoIdentificacion() != null)
            existing.setTipoIdentificacion(entity.getTipoIdentificacion());
        if (entity.getNombres() != null)
            existing.setNombres(entity.getNombres());
        if (entity.getApellidos() != null)
            existing.setApellidos(entity.getApellidos());
        if (entity.getTelefono() != null)
            existing.setTelefono(entity.getTelefono());
        if (entity.getDireccion() != null)
            existing.setDireccion(entity.getDireccion());
        if (entity.getEntidadEducativa() != null)
            existing.setEntidadEducativa(entity.getEntidadEducativa());
        if (entity.getEntidadSs() != null)
            existing.setEntidadSs(entity.getEntidadSs());
        if (entity.getGrado() != null)
            existing.setGrado(entity.getGrado());
        if (entity.getActivo() != null)
            existing.setActivo(entity.getActivo());

        return mapToResponseDTO(repository.save(existing));
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
