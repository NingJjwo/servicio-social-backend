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
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final EntidadRepository entidadRepository;
    private final GradoRepository gradoRepository;
    private final AuditoriaService auditoriaService;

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

        if (request.correo() != null && !request.correo().equalsIgnoreCase(existing.getCorreo())
                && repository.existsByCorreo(request.correo())) {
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

    private List<String> applyChanges(Usuario existing, UsuarioUpdateRequest request) {
        List<String> changes = new ArrayList<>();
        applyChange(changes, "identificacion", existing.getIdentificacion(), request.identificacion(),
                request.identificacion(), existing::setIdentificacion);
        TipoIdentificacion tipoIdentificacion = resolveTipoIdentificacion(request.tipoIdentificacion());
        applyChange(changes, "tipoIdentificacion",
                typeName(existing.getTipoIdentificacion()), typeName(tipoIdentificacion),
                tipoIdentificacion, existing::setTipoIdentificacion);
        applyChange(changes, "nombres", existing.getNombres(), request.nombres(),
                request.nombres(), existing::setNombres);
        applyChange(changes, "apellidos", existing.getApellidos(), request.apellidos(),
                request.apellidos(), existing::setApellidos);
        applyChange(changes, "correo", existing.getCorreo(), request.correo(),
                request.correo(), existing::setCorreo);
        applyChange(changes, "telefono", existing.getTelefono(), request.telefono(),
                request.telefono(), existing::setTelefono);
        applyChange(changes, "direccion", existing.getDireccion(), request.direccion(),
                request.direccion(), existing::setDireccion);
        Entidad entidadEducativa = resolveEntidad(request.entidadEducativa());
        applyChange(changes, "entidadEducativa",
                entityName(existing.getEntidadEducativa()), entityName(entidadEducativa),
                entidadEducativa, existing::setEntidadEducativa);
        Entidad entidadSs = resolveEntidad(request.entidadSs());
        applyChange(changes, "entidadSs",
                entityName(existing.getEntidadSs()), entityName(entidadSs),
                entidadSs, existing::setEntidadSs);
        Grado grado = resolveGrado(request.grado());
        applyChange(changes, "grado",
                gradoName(existing.getGrado()), gradoName(grado),
                grado, existing::setGrado);
        applyChange(changes, "activo", String.valueOf(existing.getActivo()), String.valueOf(request.activo()),
                request.activo(), existing::setActivo);
        return changes;
    }

    private <T> void applyChange(List<String> changes, String label, String oldDisplay, String newDisplay,
            T newValue, Consumer<T> setter) {
        if (newValue == null || Objects.equals(oldDisplay, newDisplay)) {
            return;
        }
        changes.add(" | " + label + ": '" + oldDisplay + "'->'" + newDisplay + "'");
        setter.accept(newValue);
    }

    private TipoIdentificacion resolveTipoIdentificacion(UUID id) {
        return id == null ? null : tipoIdentificacionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de identificación no encontrado: " + id));
    }

    private Entidad resolveEntidad(UUID id) {
        return id == null ? null : entidadRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada: " + id));
    }

    private Grado resolveGrado(UUID id) {
        return id == null ? null : gradoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado: " + id));
    }

    private String typeName(TipoIdentificacion tipo) {
        return tipo != null ? tipo.getTipo() : null;
    }

    private String entityName(Entidad entidad) {
        return entidad != null ? entidad.getNombre() : null;
    }

    private String gradoName(Grado grado) {
        return grado != null ? grado.getNombre() : null;
    }

    @Transactional
    public GenericResponse delete(UUID id) {
        repository.deleteById(id);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "ELIMINACION",
                "Usuario eliminado id=" + id);
        return GenericResponse.builder().mensaje("Usuario eliminado exitosamente").build();
    }
}