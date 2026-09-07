package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.usuarioDTO.RoleUpdateRequestDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioRoleResponseDTO;
import com.mgj.servicio_social.exception.BadRequestException;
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

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RoleManagementService {

    private final Keycloak keycloak;
    private final EmailService emailService;
    private final AuditoriaService auditoriaService;

    @Value("${keycloak.realm}")
    private String realm;

    public List<UsuarioRoleResponseDTO> getAllUsersWithRoles() {
        UsersResource usersResource = keycloak.realm(realm).users();
        List<UserRepresentation> keycloakUsers = usersResource.list();

        return keycloakUsers.stream().map(ku -> {
            UserResource userResource = usersResource.get(ku.getId());
            List<String> roles = userResource.roles().realmLevel().listEffective().stream()
                    .map(RoleRepresentation::getName)
                    .filter(name -> !name.startsWith("default-roles") && !name.equals("offline_access")
                            && !name.equals("uma_authorization"))
                    .collect(Collectors.toList());

            UserRepresentation user = userResource.toRepresentation();
            Boolean activo = user.getEnabled() != null ? user.getEnabled() : Boolean.TRUE;

            return new UsuarioRoleResponseDTO(
                    UUID.fromString(ku.getId()),
                    ku.getEmail(),
                    ku.getFirstName(),
                    ku.getLastName(),
                    roles,
                    activo);
        }).collect(Collectors.toList());
    }

    public void updateRoles(UUID userId, RoleUpdateRequestDTO request) {
        validateRoleConflicts(request.roles());

        UserResource userResource = keycloak.realm(realm).users().get(userId.toString());
        List<RoleRepresentation> currentRoles = userResource.roles().realmLevel().listAll();

        List<RoleRepresentation> rolesToRemove = currentRoles.stream()
                .filter(r -> !r.getName().startsWith("default-roles"))
                .collect(Collectors.toList());
        if (!rolesToRemove.isEmpty()) {
            userResource.roles().realmLevel().remove(rolesToRemove);
        }

        List<RoleRepresentation> rolesToAdd = request.roles().stream()
                .map(roleName -> keycloak.realm(realm).roles().get(roleName).toRepresentation())
                .collect(Collectors.toList());

        if (!rolesToAdd.isEmpty()) {
            userResource.roles().realmLevel().add(rolesToAdd);
        }

        emailService.enviarNotificacionCambioRol(userResource.toRepresentation().getEmail(), request.roles());
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ROL",
                "Roles actualizados para usuario keycloak=" + userId
                        + " | nuevos roles=" + request.roles());
    }

    public void revokeAccess(UUID userId) {
        UserResource userResource = keycloak.realm(realm).users().get(userId.toString());
        userResource.logout();

        UserRepresentation user = userResource.toRepresentation();
        user.setEnabled(false);
        userResource.update(user);
        auditoriaService.registrar(SecurityUtils.getCurrentUserId(), "CAMBIO_ESTADO",
                "Acceso revocado para usuario keycloak=" + userId);
    }

    private void validateRoleConflicts(List<String> roles) {
        boolean hasEstudiante = roles.stream().anyMatch(r -> r.equalsIgnoreCase("Estudiante"));
        boolean hasAdmin = roles.stream().anyMatch(r -> r.equalsIgnoreCase("Admin"));
        boolean hasCoordinador = roles.stream().anyMatch(r -> r.equalsIgnoreCase("Coordinador"));
        boolean hasEntidad = roles.stream().anyMatch(r -> r.equalsIgnoreCase("Entidad"));

        if (hasEstudiante && (hasAdmin || hasCoordinador || hasEntidad)) {
            throw new BadRequestException(
                    "Conflicto de roles: Un estudiante no puede tener roles administrativos o de entidad");
        }
    }
}
