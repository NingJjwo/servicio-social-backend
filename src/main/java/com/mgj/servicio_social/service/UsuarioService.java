package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.usuarioDTO.UsuarioResponseDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioUpdateRequest;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final AuditoriaService auditoriaService;

    private final EntidadRepository entidadRepository;
    private final GradoRepository gradoRepository;
    private final UsuarioRepository repository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;

    private final List<FieldRule<?>> RULES = List.of(
            new FieldRule<String>("identificacion", Usuario::getIdentificacion, UsuarioUpdateRequest::identificacion, Function.identity(), Usuario::setIdentificacion),
            new FieldRule<TipoIdentificacion>("tipoIdentificacion", Usuario::getTipoIdentificacion, u -> resolveTipoIdentificacion(u.tipoIdentificacion()), TipoIdentificacion::getTipo, Usuario::setTipoIdentificacion),
            new FieldRule<String>("nombres", Usuario::getNombres, UsuarioUpdateRequest::nombres, Function.identity(), Usuario::setNombres),
            new FieldRule<String>("apellidos", Usuario::getApellidos, UsuarioUpdateRequest::apellidos, Function.identity(), Usuario::setApellidos),
            new FieldRule<String>("correo", Usuario::getCorreo, UsuarioUpdateRequest::correo, Function.identity(), Usuario::setCorreo),
            new FieldRule<String>("telefono", Usuario::getTelefono, UsuarioUpdateRequest::telefono, Function.identity(), Usuario::setTelefono),
            new FieldRule<String>("direccion", Usuario::getDireccion, UsuarioUpdateRequest::direccion, Function.identity(), Usuario::setDireccion),
            new FieldRule<Entidad>("entidadEducativa", Usuario::getEntidadEducativa, u -> resolveEntidad(u.entidadEducativa()), Entidad::getNombre, Usuario::setEntidadEducativa),
            new FieldRule<Entidad>("entidadSs", Usuario::getEntidadSs, u -> resolveEntidad(u.entidadSs()), Entidad::getNombre, Usuario::setEntidadSs),
            new FieldRule<Grado>("grado", Usuario::getGrado, u -> resolveGrado(u.grado()), Grado::getNombre, Usuario::setGrado),
            new FieldRule<Boolean>("activo", Usuario::getActivo, UsuarioUpdateRequest::activo, String::valueOf, Usuario::setActivo));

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
    public GenericListData<UsuarioResponseDTO> findByActivo(Boolean activo) {
        return GenericListData.<UsuarioResponseDTO>builder()
                .data(repository.findByActivo(activo).stream().map(UsuarioResponseDTO::from).toList())
                .build();
    }

    @Transactional(readOnly = true)
    public GenericListData<UsuarioResponseDTO> findByEntidadEducativaId(UUID entidadId) {
        return GenericListData.<UsuarioResponseDTO>builder()
                .data(repository.findByEntidadEducativa_IdAndGradoIsNotNull(entidadId).stream()
                        .map(UsuarioResponseDTO::from).toList())
                .build();
    }

    @Transactional(readOnly = true)
    public GenericListData<UsuarioResponseDTO> findByEntidadSsId(UUID entidadId) {
        return GenericListData.<UsuarioResponseDTO>builder()
                .data(repository.findByEntidadSs_Id(entidadId).stream().map(UsuarioResponseDTO::from).toList())
                .build();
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

        if (hasCorreoConflict(request.correo(), existing.getCorreo())) {
            throw new BadRequestException("El correo ya está registrado: " + request.correo());
        }

        List<String> changes = applyChanges(existing, request);

        if (changes.isEmpty()) {
            return UsuarioResponseDTO.from(existing);
        }

        UsuarioResponseDTO result = UsuarioResponseDTO.from(repository.save(existing));
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "EDICION",
                "Usuario actualizado id=" + id + String.join("", changes));
        return result;
    }

    @Transactional
    public GenericResponse delete(UUID id) {
        Usuario existing = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con ID: " + id));
        repository.delete(existing);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Usuario eliminado id=" + id + " correo=" + existing.getCorreo());
        return GenericResponse.builder().mensaje("Usuario eliminado exitosamente").build();
    }

    private boolean hasCorreoConflict(String requestedCorreo, String currentCorreo) {
        if (requestedCorreo == null) {
            return false;
        }
        if (requestedCorreo.equalsIgnoreCase(currentCorreo)) {
            return false;
        }
        return repository.existsByCorreo(requestedCorreo);
    }

    private List<String> applyChanges(Usuario existing, UsuarioUpdateRequest request) {
        List<String> changes = new ArrayList<>();
        for (FieldRule<?> rule : RULES) {
            applyRule(existing, request, rule, changes);
        }
        return changes;
    }

    private <T> void applyRule(Usuario existing, UsuarioUpdateRequest request, FieldRule<T> rule, List<String> changes) {
        T currentValue = rule.current().apply(existing);
        T desiredValue = rule.desired().apply(request);
        if (desiredValue == null) {
            return;
        }
        String currentDescription = describe(rule, currentValue);
        String desiredDescription = describe(rule, desiredValue);
        if (Objects.equals(currentDescription, desiredDescription)) {
            return;
        }
        changes.add(" | " + rule.label() + ": '" + currentDescription + "'->'" + desiredDescription + "'");
        rule.setter().accept(existing, desiredValue);
    }

    private <T> String describe(FieldRule<T> rule, T value) {
        return value == null ? null : rule.display().apply(value);
    }

    private TipoIdentificacion resolveTipoIdentificacion(UUID id) {
        if (id == null) {
            return null;
        }
        return tipoIdentificacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de identificación no encontrado: " + id));
    }

    private Entidad resolveEntidad(UUID id) {
        if (id == null) {
            return null;
        }
        return entidadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada: " + id));
    }

    private Grado resolveGrado(UUID id) {
        if (id == null) {
            return null;
        }
        return gradoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado: " + id));
    }

    private record FieldRule<T>(String label,
            Function<Usuario, T> current,
            Function<UsuarioUpdateRequest, T> desired,
            Function<T, String> display,
            BiConsumer<Usuario, T> setter) {
    }
}