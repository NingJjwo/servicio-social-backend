package com.mgj.servicio_social.service;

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
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        return new UsuarioResponseDTO(
                usuario.getIdentificacion(),
                usuario.getTipoIdentificacion() != null ? usuario.getTipoIdentificacion().getTipo() : null,
                usuario.getNombres(),
                usuario.getApellidos(),
                usuario.getCorreo(),
                usuario.getTelefono(),
                usuario.getDireccion(),
                usuario.getEntidadEducativa() != null ? usuario.getEntidadEducativa().getNombre() : null,
                usuario.getEntidadSs() != null ? usuario.getEntidadSs().getNombre() : null,
                usuario.getActivo()
        );
    }

    @Transactional(readOnly = true)
    public Usuario findByCorreo(String correo) {
        return repository.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con correo: " + correo));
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
            throw new RuntimeException("El correo ya está registrado");
        }
        return repository.save(entity);
    }

    @Transactional
    public Usuario update(UUID id, Usuario entity) {
        Usuario existing = repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
        existing.setIdentificacion(entity.getIdentificacion());
        existing.setTipoIdentificacion(entity.getTipoIdentificacion());
        existing.setNombres(entity.getNombres());
        existing.setApellidos(entity.getApellidos());
        existing.setTelefono(entity.getTelefono());
        existing.setDireccion(entity.getDireccion());
        existing.setEntidadEducativa(entity.getEntidadEducativa());
        existing.setEntidadSs(entity.getEntidadSs());
        existing.setActivo(entity.getActivo());
        return repository.save(existing);
    }

    @Transactional
    public void delete(UUID id) {
        repository.deleteById(id);
    }
}
