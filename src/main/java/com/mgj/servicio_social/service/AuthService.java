package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.dto.usuarioDTO.AdminUserCreateRequestDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.PasswordResetToken;
import com.mgj.servicio_social.model.PoliticaPrivacidad;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.repository.PasswordResetTokenRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;

import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final EmailService emailService;
    private final PrivacyService privacyService;
    private final AuditoriaService auditoriaService;

    private final Keycloak keycloakAdminClient;
    private final UsuarioRepository usuarioRepository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final EntidadRepository entidadRepository;
    private final GradoRepository gradoRepository;
    private final PasswordResetTokenRepository tokenRepository;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${app.password-reset-token-expiry:15}")
    private int tokenExpiry;

    @Transactional
    public void registrarEstudiante(RegisterRequestDTO request) {
        registrarUsuario(request, true);
    }

    @Transactional
    public void registrarUsuario(RegisterRequestDTO request) {
        registrarUsuario(request, true);
    }

    @Transactional
    public void registrarUsuario(AdminUserCreateRequestDTO request) {
        registrarUsuario(new RegisterRequestDTO(
                request.identificacion(),
                request.idTipoIdentificacion(),
                request.nombres(),
                request.apellidos(),
                request.telefono(),
                request.direccion(),
                request.correo(),
                request.clave(),
                request.genero(),
                request.idGrado(),
                request.idEntidadEducativa(),
                request.idEntidadSs(),
                request.fechaNacimiento(),
                false,
                null), false);
    }

    private void registrarUsuario(RegisterRequestDTO request, boolean asignarRolPredeterminado) {
        if (usuarioRepository.existsByCorreo(request.correo())) {
            throw new BadRequestException("Ya existe un usuario registrado con el correo: " + request.correo());
        }

        TipoIdentificacion tipoIdentificacion = tipoIdentificacionRepository
                .findById(request.idTipoIdentificacion())
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de identificación no encontrado"));

        Entidad entidadEducativa = resolveEntidad(request.idEntidadEducativa(), "Entidad educativa no encontrada");
        Entidad entidadSs = resolveEntidad(request.idEntidadSs(), "Entidad de servicio social no encontrada");
        Grado grado = Optional.ofNullable(request.idGrado())
                .map(id -> gradoRepository.findById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado")))
                .orElse(null);

        UUID officialId = UUID.randomUUID();
        createUserInKeycloak(request, officialId, asignarRolPredeterminado);

        usuarioRepository.save(buildUsuario(request, tipoIdentificacion, entidadEducativa, entidadSs, grado, officialId));
        registrarConsentimientoSiAcepta(officialId, request);
        auditoriaService.registrar(officialId, "CREACION",
                "Usuario registrado: correo=" + request.correo() + ", id=" + officialId);
    }

    @Transactional
    public void forgotPassword(String correo) {
        String correoLimpio = correo.trim().toLowerCase();
        log.info("Iniciando recuperación de contraseña en Keycloak para: {}", correoLimpio);

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();
        List<UserRepresentation> users = usersResource.searchByEmail(correoLimpio, true);

        if (users.isEmpty()) {
            log.warn("USUARIO NO ENCONTRADO EN KEYCLOAK: {}", correoLimpio);
            return;
        }

        UserRepresentation user = users.get(0);
        log.info("Usuario encontrado en Keycloak: {} (ID: {})", user.getUsername(), user.getId());

        String codigo = String.format("%06d", RANDOM.nextInt(1_000_000));
        tokenRepository.deleteByCorreo(correoLimpio);
        tokenRepository.save(PasswordResetToken.builder()
                .token(codigo)
                .correo(correoLimpio)
                .fechaExpiracion(LocalDateTime.now().plusMinutes(tokenExpiry))
                .build());
        emailService.enviarCodigoRecuperacion(correoLimpio, codigo);
    }

    @Transactional
    public void resetPassword(String token, String nuevaClave) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new BadRequestException("Código de verificación inválido o expirado."));

        if (resetToken.estaExpirado()) {
            tokenRepository.delete(resetToken);
            throw new BadRequestException("El código de verificación ha expirado.");
        }

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();
        List<UserRepresentation> users = usersResource.searchByEmail(resetToken.getCorreo(), true);

        if (users.isEmpty()) {
            throw new RuntimeException("No se encontró el usuario en el sistema de autenticación.");
        }

        setUserPasswordCredential(usersResource.get(users.get(0).getId()), nuevaClave);
        tokenRepository.delete(resetToken);
    }

    private void createUserInKeycloak(RegisterRequestDTO request, UUID dbId, boolean asignarRolPredeterminado) {
        UserRepresentation userRepresentation = buildUserRepresentation(request, dbId);
        UsersResource usersResource = keycloakAdminClient.realm(realm).users();

        try (Response response = usersResource.create(userRepresentation)) {
            if (response.getStatus() == Response.Status.CREATED.getStatusCode()) {
                String keycloakIdStr = extraerKeycloakId(response.getHeaderString("Location"));
                UserResource userResource = usersResource.get(keycloakIdStr);

                configureUserAttributes(userResource, request, dbId);
                setUserPasswordCredential(userResource, request.clave());
                if (asignarRolPredeterminado) {
                    assignDefaultRole(userResource, request);
                }
            } else if (response.getStatus() == Response.Status.CONFLICT.getStatusCode()) {
                throw new BadRequestException("El correo ya existe en el sistema de autenticación.");
            } else {
                throw new RuntimeException("Error al crear usuario en Keycloak. Status: " + response.getStatus());
            }
        }
    }

    private Entidad resolveEntidad(UUID id, String errorMessage) {
        return Optional.ofNullable(id)
                .map(i -> entidadRepository.findById(i)
                        .orElseThrow(() -> new ResourceNotFoundException(errorMessage)))
                .orElse(null);
    }

    private Usuario buildUsuario(RegisterRequestDTO request, TipoIdentificacion tipoIdentificacion,
            Entidad entidadEducativa, Entidad entidadSs, Grado grado, UUID officialId) {
        return Usuario.builder()
                .id(officialId)
                .identificacion(request.identificacion())
                .tipoIdentificacion(tipoIdentificacion)
                .nombres(request.nombres())
                .apellidos(request.apellidos())
                .telefono(request.telefono())
                .direccion(request.direccion())
                .correo(request.correo())
                .genero(request.genero())
                .grado(grado)
                .entidadEducativa(entidadEducativa)
                .entidadSs(entidadSs)
                .fechaNacimiento(request.fechaNacimiento())
                .activo(true)
                .build();
    }

    private UserRepresentation buildUserRepresentation(RegisterRequestDTO request, UUID dbId) {
        UserRepresentation rep = new UserRepresentation();
        rep.setUsername(request.correo());
        rep.setFirstName(request.nombres());
        rep.setLastName(request.apellidos());
        rep.setEmail(request.correo());
        rep.setEnabled(true);
        rep.setEmailVerified(true);

        setIdentityAttributes(rep, request, dbId);
        setEntidadAttributes(rep, request);

        return rep;
    }

    private void setIdentityAttributes(UserRepresentation rep, RegisterRequestDTO request, UUID dbId) {
        rep.singleAttribute("identificacion", request.identificacion());
        rep.singleAttribute("ID", dbId.toString());
        rep.singleAttribute("id", dbId.toString());
        rep.singleAttribute("ss-id", dbId.toString());
    }

    private void setEntidadAttributes(UserRepresentation rep, RegisterRequestDTO request) {
        if (request.idEntidadEducativa() != null) {
            rep.singleAttribute("id_ent_edu", request.idEntidadEducativa().toString());
            rep.singleAttribute("ss-id-ent-edu", request.idEntidadEducativa().toString());
        }

        if (request.idEntidadSs() != null) {
            rep.singleAttribute("id_ent_ss", request.idEntidadSs().toString());
            rep.singleAttribute("ss-id-ent-ss", request.idEntidadSs().toString());
        }
    }

    private void configureUserAttributes(UserResource userResource, RegisterRequestDTO request, UUID dbId) {
        UserRepresentation createdUser = userResource.toRepresentation();
        if (createdUser.getAttributes() == null) {
            createdUser.setAttributes(new HashMap<>());
        }
        createdUser.singleAttribute("identificacion", request.identificacion());
        createdUser.singleAttribute("ID", dbId.toString());
        createdUser.singleAttribute("id", dbId.toString());
        createdUser.singleAttribute("ss-id", dbId.toString());
        userResource.update(createdUser);
    }

    private void setUserPasswordCredential(UserResource userResource, String password) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);
        userResource.resetPassword(credential);
    }

    private void assignDefaultRole(UserResource userResource, RegisterRequestDTO request) {
        try {
            String roleName = resolveRoleName(request);
            RoleRepresentation userRole = keycloakAdminClient.realm(realm).roles().get(roleName).toRepresentation();
            userResource.roles().realmLevel().add(List.of(userRole));
        } catch (Exception e) {
            log.error("Error al asignar rol predeterminado: {}", e.getMessage());
            throw new RuntimeException("No se pudo asignar el rol predeterminado al usuario", e);
        }
    }

    private String extraerKeycloakId(String location) {
        if (location == null || !location.contains("/")) {
            throw new RuntimeException("Respuesta de Keycloak no contiene un Location válido");
        }
        return location.substring(location.lastIndexOf("/") + 1);
    }

    private String resolveRoleName(RegisterRequestDTO request) {
        if (request.idEntidadSs() != null) {
            return "Entidad";
        }
        boolean isCoordinator = request.idGrado() == null && request.idEntidadEducativa() != null;
        if (isCoordinator) {
            return "Coordinador";
        }
        return "Estudiante";
    }

    private void registrarConsentimientoSiAcepta(UUID officialId, RegisterRequestDTO request) {
        if (!Boolean.TRUE.equals(request.aceptaTerminos())) {
            return;
        }
        PoliticaPrivacidad actual = privacyService.getPoliticaActual();
        boolean esMenor = request.fechaNacimiento() != null
                && request.fechaNacimiento().plusYears(18).isAfter(LocalDate.now());
        privacyService.registrarConsentimiento(officialId, actual.getId(), esMenor, request.acudienteNombre(), "REGISTRO_INICIAL");
    }
}
