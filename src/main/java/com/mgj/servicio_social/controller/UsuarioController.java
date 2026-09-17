package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.usuarioDTO.UsuarioResponseDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioUpdateRequest;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Admin', 'Coordinador')")
@Tag(name = "Usuarios del Sistema", description = "Gestión de los perfiles para estudiantes, administradores y personal de las entidades")
public class UsuarioController {

    private final UsuarioService service;

    @Operation(summary = "Obtener perfil propio", description = "Devuelve los datos del usuario autenticado actualmente.")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public UsuarioResponseDTO getMe() {
        return service.findCurrentUser();
    }

    @Operation(summary = "Examinar un usuario en particular", description = "Recoge los datos del perfil privado de un usuario partiendo estrictamente de su UUID referencial.")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public UsuarioResponseDTO findById(
            @Parameter(description = "Identificador central de base de datos") @PathVariable UUID id) {
        return service.findById(id);
    }

    @Operation(summary = "Examinar un usuario por correo", description = "Busca a un usuario usando su dirección de correo electrónico (útil cuando el token no trae el UUID).")
    @GetMapping("/correo/{correo}")
    @PreAuthorize("isAuthenticated()")
    public UsuarioResponseDTO findByCorreo(
            @Parameter(description = "Correo del usuario") @PathVariable String correo) {
        return service.findByCorreoDto(correo);
    }

    @Operation(summary = "Filtrar integrantes de universidad", description = "Produce el catálogo de estudiantes y decanos que pertenecen nativamente a la misma universidad.")
    @GetMapping("/entidad-educativa/{entidadId}")
    public GenericListData<UsuarioResponseDTO> findByEntidadEducativa(
            @Parameter(description = "ID raíz de la facultad/universidad") @PathVariable UUID entidadId) {
        return GenericListData.<UsuarioResponseDTO>builder()
                .data(service.findByEntidadEducativaId(entidadId))
                .build();
    }

    @Operation(summary = "Usuarios inactivos o activos", description = "Separa funcionalmente la cantidad de perfiles dados de baja temporal frente a los habilitados.")
    @GetMapping("/estado/{activo}")
    public GenericListData<UsuarioResponseDTO> findByActivo(
            @Parameter(description = "Booleano que señala si están habilitados (true) o suspendidos (false)") @PathVariable Boolean activo) {
        return GenericListData.<UsuarioResponseDTO>builder()
                .data(service.findByActivo(activo))
                .build();
    }

    @Operation(summary = "Participantes por entidad receptora", description = "Extrae todos los usuarios asignados operativamente a una entidad de servicio social.")
    @GetMapping("/entidad-ss/{entidadId}")
    public GenericListData<UsuarioResponseDTO> findByEntidadSs(
            @Parameter(description = "UUID base de la entidad receptora") @PathVariable UUID entidadId) {
        return GenericListData.<UsuarioResponseDTO>builder()
                .data(service.findByEntidadSsId(entidadId))
                .build();
    }

    @Operation(summary = "Sincronizar correcciones de perfil", description = "Actúa cambiando de golpe números de teléfono, correos de contacto o las respectivas contraseñas vinculadas.")
    @PutMapping("/{id}")
    public UsuarioResponseDTO update(
            @Parameter(description = "UUID personal referenciado a cambiar") @PathVariable UUID id,
            @Valid @RequestBody UsuarioUpdateRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Expulsar/Eliminar cuenta", description = "Ejecuta un borrado profundo para deshacer la existencia del perfil en el flujo arquitectónico normal.")
    @DeleteMapping("/{id}")
    public GenericResponse delete(@Parameter(description = "UUID central a depurar") @PathVariable UUID id) {
        service.delete(id);
        return GenericResponse.builder().mensaje("Usuario eliminado exitosamente").build();
    }
}