package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.usuarioDTO.RoleUpdateRequestDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioRoleResponseDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.EmailNormalizer;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleManagementService {

    private static final int KEYCLOAK_BATCH_SIZE = 100;

    private final Keycloak keycloak;
    private final EmailService emailService;
    private final AuditoriaService auditoriaService;
    private final UsuarioRepository usuarioRepository;

    @Value("${keycloak.realm}")
    private String realm;

    @Transactional(readOnly = true)
    public List<UsuarioRoleResponseDTO> getAllUsersWithRoles() {
        UsersResource usersResource = keycloak.realm(realm).users();
        Map<String, UserRepresentation> keycloakByCorreo = fetchAllKeycloakUsersByCorreo(usersResource);

        return usuarioRepository.findAll().stream()
                .map(usuario -> toResponse(usuario, keycloakByCorreo.get(normalizarCorreo(usuario.getCorreo())), usersResource))
                .sorted(Comparator.comparing(UsuarioRoleResponseDTO::apellidos)
                        .thenComparing(UsuarioRoleResponseDTO::nombres))
                .collect(Collectors.toList());
    }

    @Transactional
    public void updateRoles(UUID userId, RoleUpdateRequestDTO request) {
        validateRoleConflicts(request.roles());

        Usuario usuario = findUsuarioOrThrow(userId);
        UserResource userResource = resolveUserResourceByCorreo(usuario.getCorreo());

        removerRolesExistentes(userResource);
        asignarRolesSolicitados(userResource, request.roles());

        emailService.enviarNotificacionCambioRol(userResource.toRepresentation().getEmail(), request.roles());
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ROL",
                "Roles actualizados para usuario db=" + userId
                        + " | nuevos roles=" + request.roles());
    }

    @Transactional
    public void revokeAccess(UUID userId) {
        Usuario usuario = findUsuarioOrThrow(userId);
        String correo = usuario.getCorreo();

        try {
            UserResource userResource = resolveUserResourceByCorreo(correo);
            userResource.logout();

            UserRepresentation user = userResource.toRepresentation();
            user.setEnabled(false);
            userResource.update(user);
        } catch (ResourceNotFoundException e) {
            log.warn("Usuario sin cuenta de autenticación, solo se desactiva en DB: {}", correo);
        }

        if (usuario.desactivar()) {
            usuarioRepository.save(usuario);
        }

        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Acceso revocado para usuario db=" + userId + " | activo=false");
    }

    private void removerRolesExistentes(UserResource userResource) {
        List<RoleRepresentation> currentRoles = userResource.roles().realmLevel().listAll();
        List<RoleRepresentation> rolesToRemove = currentRoles.stream()
                .filter(r -> !r.getName().startsWith("default-roles"))
                .collect(Collectors.toList());
        if (!rolesToRemove.isEmpty()) {
            userResource.roles().realmLevel().remove(rolesToRemove);
        }
    }

    private void asignarRolesSolicitados(UserResource userResource, List<String> roleNames) {
        List<RoleRepresentation> rolesToAdd = roleNames.stream()
                .map(roleName -> keycloak.realm(realm).roles().get(roleName).toRepresentation())
                .collect(Collectors.toList());
        if (!rolesToAdd.isEmpty()) {
            userResource.roles().realmLevel().add(rolesToAdd);
        }
    }

    private UsuarioRoleResponseDTO toResponse(Usuario usuario, UserRepresentation keycloakUser, UsersResource usersResource) {
        List<String> roles = List.of();
        if (keycloakUser != null) {
            roles = usersResource.get(keycloakUser.getId()).roles().realmLevel().listEffective().stream()
                    .map(RoleRepresentation::getName)
                    .filter(name -> !name.startsWith("default-roles") && !name.equals("offline_access")
                            && !name.equals("uma_authorization"))
                    .collect(Collectors.toList());
        }
        return new UsuarioRoleResponseDTO(
                usuario.getId(),
                usuario.getCorreo(),
                usuario.getNombres(),
                usuario.getApellidos(),
                roles,
                usuario.getActivo());
    }

    private Map<String, UserRepresentation> fetchAllKeycloakUsersByCorreo(UsersResource usersResource) {
        Map<String, UserRepresentation> byCorreo = new HashMap<>();
        int first = 0;
        List<UserRepresentation> page;
        do {
            page = usersResource.list(first, KEYCLOAK_BATCH_SIZE);
            for (UserRepresentation user : page) {
                String correo = user.getEmail() != null ? user.getEmail() : user.getUsername();
                if (correo == null) {
                    continue;
                }
                byCorreo.putIfAbsent(normalizarCorreo(correo), user);
            }
            first += page.size();
        } while (page.size() == KEYCLOAK_BATCH_SIZE);
        return byCorreo;
    }

    private Usuario findUsuarioOrThrow(UUID userId) {
        return usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado en la base de datos con ID: " + userId));
    }

    private UserResource resolveUserResourceByCorreo(String correo) {
        List<UserRepresentation> matches = keycloak.realm(realm).users().searchByEmail(normalizarCorreo(correo), true);
        if (matches.isEmpty()) {
            throw new ResourceNotFoundException("El usuario no tiene cuenta en el sistema de autenticación: " + correo);
        }
        return keycloak.realm(realm).users().get(matches.get(0).getId());
    }

    private String normalizarCorreo(String correo) {
        String normalizado = EmailNormalizer.normalize(correo);
        return normalizado == null ? "" : normalizado;
    }

    private void validateRoleConflicts(List<String> roles) {
        Set<String> roleSet = roles.stream()
                .map(r -> r != null ? r.trim().toLowerCase(Locale.ROOT) : "")
                .collect(Collectors.toSet());

        boolean hasEstudiante = roleSet.contains("estudiante");
        boolean hasAdmin = roleSet.contains("admin");
        boolean hasCoordinador = roleSet.contains("coordinador");
        boolean hasEntidad = roleSet.contains("entidad");

        if (hasEstudiante && (hasAdmin || hasCoordinador || hasEntidad)) {
            throw new BadRequestException(
                    "Conflicto de roles: Un estudiante no puede tener roles administrativos o de entidad");
        }
    }
}