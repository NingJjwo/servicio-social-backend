package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository repository;

    @Transactional(readOnly = true)
    public List<Usuario> findAll() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Usuario findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado"));
    }

    @Transactional(readOnly = true)
    public Usuario findByCorreo(String correo) {
        return repository.findByCorreo(correo)
                .orElseThrow(() -> new RuntimeException("Usuario no encontrado con correo: " + correo));
    }

    @Transactional(readOnly = true)
    public List<Usuario> findByRol(BigDecimal rol) {
        return repository.findByRol(rol);
    }

    @Transactional(readOnly = true)
    public List<Usuario> findByActivo(Boolean activo) {
        return repository.findByActivo(activo);
    }
    
    @Transactional(readOnly = true)
    public List<Usuario> findByEntidadEducativaId(UUID entidadId) {
        return repository.findByEntidadEducativa_Id(entidadId);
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
        Usuario existing = findById(id);
        existing.setIdentificacion(entity.getIdentificacion());
        existing.setTipoIdentificacion(entity.getTipoIdentificacion());
        existing.setNombres(entity.getNombres());
        existing.setApellidos(entity.getApellidos());
        existing.setTelefono(entity.getTelefono());
        existing.setDireccion(entity.getDireccion());
        existing.setRol(entity.getRol());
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
