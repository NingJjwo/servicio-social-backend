package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.mgj.servicio_social.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('Admin', 'Coordinador')")
@Tag(name = "Usuarios del Sistema", description = "Gestión de los perfiles para estudiantes, administradores y personal de las entidades")
@Slf4j
public class UsuarioController {

    private final UsuarioService service;

    @Operation(summary = "Obtener perfil propio", description = "Devuelve los datos del usuario autenticado actualmente.")
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> getMe(JwtAuthenticationToken token) {
        log.info("[UsuarioController] Intentando resolver '/me' para identificar al estudiante/usuario.");
        Object idUsuarioStr = token.getTokenAttributes().get("ss-id");
        
        if (idUsuarioStr == null) {
            log.error("El JWT no contiene 'ss-id'. Claims recibidos: {}", token.getTokenAttributes().keySet());
            throw new BadRequestException("No se pudo identificar al usuario. El claim 'ss-id' no existe en el token.");
        }
        
        try {
            UUID id = UUID.fromString(idUsuarioStr.toString());
            log.info("Usuario identificado correctamente con UUID: {}", id);
            return ResponseEntity.ok(service.findById(id));
        } catch (IllegalArgumentException e) {
            log.error("El 'ss-id' no es un UUID válido: {}", idUsuarioStr);
            throw new BadRequestException("Formato de ss-id incorrecto.");
        }
    }

    @Operation(summary = "Examinar un usuario en particular", description = "Recoge los datos del perfil privado de un usuario partiendo estrictamente de su UUID referencial.")
    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findById(
            @Parameter(description = "Identificador central de base de datos") @PathVariable UUID id) {
        return ResponseEntity.ok(service.findById(id));
    }

    @Operation(summary = "Examinar un usuario por correo", description = "Busca a un usuario usando su dirección de correo electrónico (útil cuando el token no trae el UUID).")
    @GetMapping("/correo/{correo}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ModeloGenerico> findByCorreo(
            @Parameter(description = "Correo del usuario") @PathVariable String correo) {
        return ResponseEntity.ok(service.findByCorreoDto(correo));
    }

    @Operation(summary = "Filtrar integrantes de universidad", description = "Produce el catálogo de estudiantes y decanos que pertenecen nativamente a la misma universidad.")
    @GetMapping("/entidad-educativa/{entidadId}")
    public ResponseEntity<ModeloGenerico> findByEntidadEducativa(
            @Parameter(description = "ID raíz de la facultad/universidad") @PathVariable UUID entidadId) {
        List<Usuario> usuarios = service.findByEntidadEducativaId(entidadId);
        return ResponseEntity.ok(GenericListData.<Usuario>builder().data(usuarios).build());
    }

    @Operation(summary = "Usuarios inactivos o activos", description = "Separa funcionalmente la cantidad de perfiles dados de baja temporal frente a los habilitados.")
    @GetMapping("/estado/{activo}")
    public ResponseEntity<ModeloGenerico> findByActivo(
            @Parameter(description = "Booleano que señala si están habilitados (true) o suspendidos (false)") @PathVariable Boolean activo) {
        List<Usuario> usuarios = service.findByActivo(activo);
        return ResponseEntity.ok(GenericListData.<Usuario>builder().data(usuarios).build());
    }

    @Operation(summary = "Participantes por entidad receptora", description = "Extrae todos los usuarios asignados operativamente a una entidad de servicio social.")
    @GetMapping("/entidad-ss/{entidadId}")
    public ResponseEntity<ModeloGenerico> findByEntidadSs(
            @Parameter(description = "UUID base de la entidad receptora") @PathVariable UUID entidadId) {
        List<Usuario> usuarios = service.findByEntidadSsId(entidadId);
        return ResponseEntity.ok(GenericListData.<Usuario>builder().data(usuarios).build());
    }

    @Operation(summary = "Sincronizar correcciones de perfil", description = "Actúa cambiando de golpe números de teléfono, correos de contacto o las respectivas contraseñas vinculadas.")
    @PutMapping("/{id}")
    public ResponseEntity<ModeloGenerico> update(
            @Parameter(description = "UUID personal referenciado a cambiar") @PathVariable UUID id,
            @RequestBody Usuario entity) {
        return ResponseEntity.ok(service.update(id, entity));
    }

    @Operation(summary = "Expulsar/Eliminar cuenta", description = "Ejecuta un borrado profundo para deshacer la existencia del perfil en el flujo arquitectónico normal.")
    @DeleteMapping("/{id}")
    public ResponseEntity<ModeloGenerico> delete(@Parameter(description = "UUID central a depurar") @PathVariable UUID id) {
        service.delete(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Usuario eliminado exitosamente").build());
    }
}
