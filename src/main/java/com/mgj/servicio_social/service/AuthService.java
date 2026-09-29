package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.dto.usuarioDTO.AdminUserCreateRequestDTO;
import com.mgj.servicio_social.event.UsuarioRegistradoEvent;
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
import com.mgj.servicio_social.util.EmailNormalizer;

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
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private static final String ROL_ESTUDIANTE = "Estudiante";

    private final EmailService emailService;
    private final PrivacyService privacyService;
    private final AuditoriaService auditoriaService;

    private final Keycloak keycloakAdminClient;
    private final UsuarioRepository usuarioRepository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final EntidadRepository entidadRepository;
    private final GradoRepository gradoRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${app.password-reset-token-expiry:15}")
    private int tokenExpiry;

    @Transactional
    public void registrarEstudiante(RegisterRequestDTO request) {
        registrarUsuario(request, ROL_ESTUDIANTE);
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
                null), null);
    }

    private void registrarUsuario(RegisterRequestDTO request, String rolKeycloak) {
        String correoLimpio = request.correoNormalizado();

        if (usuarioRepository.existsByCorreo(correoLimpio)) {
            throw new BadRequestException("Ya existe un usuario registrado con el correo: " + correoLimpio);
        }

        TipoIdentificacion tipoIdentificacion = tipoIdentificacionRepository
                .findById(request.idTipoIdentificacion())
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de identificación no encontrado"));

        Entidad entidadEducativa = resolve(request.idEntidadEducativa(),
                entidadRepository::findById, "Entidad educativa no encontrada");
        Entidad entidadSs = resolve(request.idEntidadSs(),
                entidadRepository::findById, "Entidad de servicio social no encontrada");
        Grado grado = resolve(request.idGrado(), gradoRepository::findById, "Grado no encontrado");

        UUID officialId = UUID.randomUUID();
        Usuario usuario = usuarioRepository.save(buildUsuario(request, correoLimpio, tipoIdentificacion, entidadEducativa, entidadSs, grado, officialId));
        registrarConsentimientoSiAcepta(officialId, request);
        auditoriaService.registrar(officialId, "CREACION",
                "Usuario registrado: correo=" + correoLimpio + ", id=" + officialId);
        createUserInKeycloak(request, correoLimpio, officialId, rolKeycloak);
        eventPublisher.publishEvent(new UsuarioRegistradoEvent(this, usuario, request.clave()));
    }

    @Transactional
    public void forgotPassword(String correo) {
        String correoLimpio = EmailNormalizer.normalize(correo);
        log.info("Iniciando recuperación de contraseña en Keycloak para: {}", correoLimpio);

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();
        List<UserRepresentation> users = usersResource.searchByEmail(correoLimpio, true);

        if (users.isEmpty()) {
            log.warn("USUARIO NO ENCONTRADO EN KEYCLOAK: {}", correoLimpio);
            return;
        }

        UserRepresentation user = users.getFirst();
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

    public void resetPassword(String token, String nuevaClave) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new BadRequestException("Código de verificación inválido o expirado."));

        if (resetToken.estaExpirado()) {
            tokenRepository.deleteById(resetToken.getId());
            throw new BadRequestException("El código de verificación ha expirado.");
        }

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();
        List<UserRepresentation> users = usersResource.searchByEmail(resetToken.getCorreo(), true);

        if (users.isEmpty()) {
            throw new BadRequestException("No se encontró el usuario en el sistema de autenticación.");
        }

        setUserPasswordCredential(usersResource.get(users.getFirst().getId()), nuevaClave);
        tokenRepository.deleteById(resetToken.getId());
    }

    private void createUserInKeycloak(RegisterRequestDTO request, String correo, UUID dbId, String rolKeycloak) {
        UserRepresentation userRepresentation = buildUserRepresentation(request, correo, dbId);
        UsersResource usersResource = keycloakAdminClient.realm(realm).users();

        try (Response response = usersResource.create(userRepresentation)) {
            if (response.getStatus() == Response.Status.CREATED.getStatusCode()) {
                String keycloakIdStr = extraerKeycloakId(response.getHeaderString("Location"));
                UserResource userResource = usersResource.get(keycloakIdStr);
                try {
                    setUserPasswordCredential(userResource, request.clave());
                    if (rolKeycloak != null) {
                        assignRol(userResource, rolKeycloak);
                    }
                } catch (RuntimeException e) {
                    removePartiallyCreatedKeycloakUser(keycloakIdStr, usersResource);
                    throw e;
                }
            } else if (response.getStatus() == Response.Status.CONFLICT.getStatusCode()) {
                throw new BadRequestException("El correo ya existe en el sistema de autenticación.");
            } else {
                throw new RuntimeException("Error al crear usuario en Keycloak. Status: " + response.getStatus());
            }
        }
    }

    private void removePartiallyCreatedKeycloakUser(String keycloakId, UsersResource usersResource) {
        try {
            usersResource.get(keycloakId).remove();
        } catch (RuntimeException e) {
            log.error("No se pudo compensar el usuario de Keycloak parcialmente creado: {}", e.getMessage());
        }
    }

    private <T> T resolve(UUID id, Function<UUID, Optional<T>> finder, String errorMessage) {
        if (id == null) {
            return null;
        }
        return finder.apply(id)
                .orElseThrow(() -> new ResourceNotFoundException(errorMessage));
    }

    private Usuario buildUsuario(RegisterRequestDTO request, String correo, TipoIdentificacion tipoIdentificacion,
            Entidad entidadEducativa, Entidad entidadSs, Grado grado, UUID officialId) {
        return Usuario.builder()
                .id(officialId)
                .identificacion(request.identificacion())
                .tipoIdentificacion(tipoIdentificacion)
                .nombres(request.nombres())
                .apellidos(request.apellidos())
                .telefono(request.telefono())
                .direccion(request.direccion())
                .correo(correo)
                .genero(request.genero())
                .grado(grado)
                .entidadEducativa(entidadEducativa)
                .entidadSs(entidadSs)
                .fechaNacimiento(request.fechaNacimiento())
                .activo(true)
                .build();
    }

    private UserRepresentation buildUserRepresentation(RegisterRequestDTO request, String correo, UUID dbId) {
        UserRepresentation rep = new UserRepresentation();
        rep.setUsername(correo);
        rep.setFirstName(request.nombres());
        rep.setLastName(request.apellidos());
        rep.setEmail(correo);
        rep.setEnabled(true);
        rep.setEmailVerified(true);
        rep.singleAttribute("id", dbId.toString());

        return rep;
    }

    private void setUserPasswordCredential(UserResource userResource, String password) {
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(false);
        userResource.resetPassword(credential);
    }

    private void assignRol(UserResource userResource, String rol) {
        try {
            RoleRepresentation userRole = keycloakAdminClient.realm(realm).roles().get(rol).toRepresentation();
            userResource.roles().realmLevel().add(List.of(userRole));
        } catch (Exception e) {
            log.error("Error al asignar el rol {}: {}", rol, e.getMessage());
            throw new RuntimeException("No se pudo asignar el rol " + rol + " al usuario", e);
        }
    }

    private static String extraerKeycloakId(String location) {
        boolean locationInvalido = location == null || !location.contains("/");
        if (locationInvalido) {
            throw new RuntimeException("Respuesta de Keycloak no contiene un Location válido");
        }
        return location.substring(location.lastIndexOf("/") + 1);
    }

    private void registrarConsentimientoSiAcepta(UUID officialId, RegisterRequestDTO request) {
        if (!request.aceptaConsentimiento()) {
            return;
        }
        PoliticaPrivacidad actual = privacyService.getPoliticaActual();
        privacyService.registrarConsentimiento(officialId, actual.getId(), request.esMenor(), request.acudienteNombre(), "REGISTRO_INICIAL");
    }
}
