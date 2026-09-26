package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.usuarioDTO.CambioAplicado;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioResponseDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioUpdateRequest;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioUpdateValues;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final AuditoriaService auditoriaService;

    private final EntidadRepository entidadRepository;
    private final GradoRepository gradoRepository;
    private final UsuarioRepository repository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findById(UUID id) {
        return repository.findById(id)
                .map(UsuarioResponseDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findCurrentUser() {
        UUID id = SecurityUtils.getCurrentUserId();
        if (id == null) {
            throw new BadRequestException("No se pudo identificar al usuario. El claim con el ID no existe o es inválido en el token.");
        }
        return findById(id);
    }

    @Transactional(readOnly = true)
    public Usuario findByCorreo(String correo) {
        return repository.findByCorreo(correo)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correo));
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO findByCorreoDto(String correo) {
        return repository.findByCorreo(correo)
                .map(UsuarioResponseDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con correo: " + correo));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> findByActivo(Boolean activo) {
        return repository.findByActivo(activo).stream().map(UsuarioResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> findByEntidadEducativaId(UUID entidadId) {
        return repository.findByEntidadEducativa_IdAndGradoIsNotNull(entidadId).stream()
                .map(UsuarioResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> findByEntidadSsId(UUID entidadId) {
        return repository.findByEntidadSs_Id(entidadId).stream().map(UsuarioResponseDTO::from).toList();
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
    public UsuarioResponseDTO update(UUID id, UsuarioUpdateRequest request) {
        Usuario existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));

        String correoNormalizado = request.correoNormalizado();
        if (hasCorreoConflict(correoNormalizado, existing.getCorreo())) {
            throw new BadRequestException("El correo ya está registrado: " + correoNormalizado);
        }

        UsuarioUpdateValues valores = new UsuarioUpdateValues(
                request.identificacion(),
                resolveTipoIdentificacion(request.tipoIdentificacion()),
                request.nombres(),
                request.apellidos(),
                correoNormalizado,
                request.telefono(),
                request.direccion(),
                resolveEntidad(request.entidadEducativa()),
                resolveEntidad(request.entidadSs()),
                resolveGrado(request.grado()),
                request.activo());

        List<CambioAplicado> cambios = existing.aplicarCambios(valores);

        if (cambios.isEmpty()) {
            return UsuarioResponseDTO.from(existing);
        }

        UsuarioResponseDTO result = UsuarioResponseDTO.from(repository.save(existing));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Usuario actualizado id=" + id + String.join("", cambios.stream()
                        .map(c -> " | " + c.label() + ": '" + c.valorAnterior() + "'->'" + c.valorNuevo() + "'")
                        .toList()));
        return result;
    }

    @Transactional
    public void delete(UUID id) {
        Usuario existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Usuario eliminado id=" + id + " correo=" + existing.getCorreo());
    }

    private boolean hasCorreoConflict(String requestedCorreo, String currentCorreo) {
        return requestedCorreo != null
                && !requestedCorreo.equalsIgnoreCase(currentCorreo)
                && repository.existsByCorreo(requestedCorreo);
    }

    private TipoIdentificacion resolveTipoIdentificacion(UUID id) {
        return resolve(id, tipoIdentificacionRepository::findById, "Tipo de identificación no encontrado: ");
    }

    private Entidad resolveEntidad(UUID id) {
        return resolve(id, entidadRepository::findById, "Entidad no encontrada: ");
    }

    private Grado resolveGrado(UUID id) {
        return resolve(id, gradoRepository::findById, "Grado no encontrado: ");
    }

    private <T> T resolve(UUID id, Function<UUID, Optional<T>> finder, String errorPrefix) {
        if (id == null) {
            return null;
        }
        return finder.apply(id)
                .orElseThrow(() -> new ResourceNotFoundException(errorPrefix + id));
    }
}