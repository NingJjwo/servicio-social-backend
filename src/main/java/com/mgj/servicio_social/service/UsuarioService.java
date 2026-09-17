package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioResponseDTO;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;
    private final AuditoriaService auditoriaService;

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findById(UUID id) {
        Usuario usuario = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        return mapToResponseDTO(usuario);
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findCurrentUser() {
        UUID id = SecurityUtils.getCurrentUserId();
        if (id == null) {
            throw new BadRequestException("No se pudo identificar al usuario. El claim con el ID no existe o es inválido en el token.");
        }
        return findById(id);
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
    public List<UsuarioResponseDTO> findByActivo(Boolean activo) {
        return repository.findByActivo(activo).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> findByEntidadEducativaId(UUID entidadId) {
        return repository.findByEntidadEducativa_IdAndGradoIsNotNull(entidadId).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> findByEntidadSsId(UUID entidadId) {
        return repository.findByEntidadSs_Id(entidadId).stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public Usuario save(Usuario entity) {
        if (repository.existsByCorreo(entity.getCorreo())) {
            throw new BadRequestException("El correo ya está registrado: " + entity.getCorreo());
        }
        Usuario saved = repository.save(entity);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CREACION",
                "Usuario creado: correo=" + saved.getCorreo());
        return saved;
    }

    @Transactional
    public UsuarioResponseDTO update(UUID id, Usuario entity) {
        Usuario existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        StringBuilder cambios = new StringBuilder("Usuario actualizado id=" + id);

        if (entity.getIdentificacion() != null) {
            cambios.append(" | identificacion: '").append(existing.getIdentificacion())
                   .append("'->'").append(entity.getIdentificacion()).append("'");
            existing.setIdentificacion(entity.getIdentificacion());
        }
        if (entity.getTipoIdentificacion() != null)
            existing.setTipoIdentificacion(entity.getTipoIdentificacion());
        if (entity.getNombres() != null) {
            cambios.append(" | nombres: '").append(existing.getNombres())
                   .append("'->'").append(entity.getNombres()).append("'");
            existing.setNombres(entity.getNombres());
        }
        if (entity.getApellidos() != null) {
            cambios.append(" | apellidos: '").append(existing.getApellidos())
                   .append("'->'").append(entity.getApellidos()).append("'");
            existing.setApellidos(entity.getApellidos());
        }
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
        if (entity.getActivo() != null) {
            cambios.append(" | activo: '").append(existing.getActivo())
                   .append("'->'").append(entity.getActivo()).append("'");
            existing.setActivo(entity.getActivo());
        }

        UsuarioResponseDTO result = mapToResponseDTO(repository.save(existing));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION", cambios.toString());
        return result;
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Usuario eliminado id=" + id);
    }
}
