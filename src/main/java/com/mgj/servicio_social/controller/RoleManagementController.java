package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.usuarioDTO.AdminUserCreateRequestDTO;
import com.mgj.servicio_social.dto.usuarioDTO.RoleUpdateRequestDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioRoleResponseDTO;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.AuthService;
import com.mgj.servicio_social.service.RoleManagementService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
@PreAuthorize("hasRole('Admin')")
@Tag(name = "Gestión de Roles", description = "Administración de roles y permisos de usuarios (Admin)")
public class RoleManagementController {

    private final RoleManagementService service;
    private final AuthService authService;

    @Operation(summary = "Crear usuario administrativo", description = "Crea un usuario.")
    @PostMapping("/users")
    public ResponseEntity<ModeloGenerico> createUser(@Valid @RequestBody AdminUserCreateRequestDTO request) {
        authService.registrarUsuario(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(GenericResponse.builder()
                        .mensaje("Usuario creado exitosamente")
                        .build());
    }

    @Operation(summary = "Listar usuarios con roles", description = "Obtiene todos los usuarios registrados junto con sus roles actuales en Keycloak.")
    @GetMapping
    public ResponseEntity<ModeloGenerico> getAllUsersWithRoles() {
        return ResponseEntity.ok(GenericListData.<UsuarioRoleResponseDTO>builder().data(service.getAllUsersWithRoles()).build());
    }

    @Operation(summary = "Actualizar roles de usuario", description = "Asigna nuevos roles a un usuario y notifica por correo electrónico.")
    @PutMapping("/{id}")
    public ResponseEntity<ModeloGenerico> updateRoles(
            @PathVariable UUID id,
            @Valid @RequestBody RoleUpdateRequestDTO request) {
        service.updateRoles(id, request);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Roles actualizados exitosamente").build());
    }

    @Operation(summary = "Revocar acceso", description = "Cierra la sesión activa del usuario y desactiva su cuenta en Keycloak.")
    @PostMapping("/{id}/revoke")
    public ResponseEntity<ModeloGenerico> revokeAccess(@PathVariable UUID id) {
        service.revokeAccess(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Acceso revocado y sesión cerrada exitosamente").build());
    }
}