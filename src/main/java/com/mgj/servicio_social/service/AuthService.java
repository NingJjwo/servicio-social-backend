package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import java.util.List;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.PasswordResetToken;
import com.mgj.servicio_social.model.PoliticaPrivacidad;
import com.mgj.servicio_social.repository.*;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final Keycloak keycloakAdminClient;
    private final UsuarioRepository usuarioRepository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final EntidadRepository entidadRepository;
    private final GradoRepository gradoRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final PrivacyService privacyService;
    private final AuditoriaService auditoriaService;

    @Value("${keycloak.realm}")
    private String realm;

    @Value("${app.password-reset-token-expiry:15}")
    private int tokenExpiry;

    @Transactional
    public void register(RegisterRequestDTO request) {
        if (usuarioRepository.existsByCorreo(request.correo())) {
            throw new BadRequestException("Ya existe un usuario registrado con el correo: " + request.correo());
        }

        TipoIdentificacion tipoIdentificacion = tipoIdentificacionRepository
                .findById(request.idTipoIdentificacion())
                .orElseThrow(() -> new ResourceNotFoundException("Tipo de identificación no encontrado"));

        Entidad entidadEducativa = Optional.ofNullable(request.idEntidadEducativa())
                .map(id -> entidadRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Entidad educativa no encontrada")))
                .orElse(null);

        Entidad entidadSs = Optional.ofNullable(request.idEntidadSs())
                .map(id -> entidadRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Entidad de servicio social no encontrada")))
                .orElse(null);

        com.mgj.servicio_social.model.Grado grado = Optional.ofNullable(request.idGrado())
                .map(id -> gradoRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Grado no encontrado")))
                .orElse(null);

        UUID officialId = UUID.randomUUID();
        createUserInKeycloak(request, officialId);

        Usuario usuario = Usuario.builder()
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

        usuarioRepository.save(usuario);

        if (Boolean.TRUE.equals(request.aceptaTerminos())) {
            PoliticaPrivacidad actual = privacyService.getPoliticaActual();
            boolean esMenor = false;
            if (request.fechaNacimiento() != null) {
                esMenor = request.fechaNacimiento().plusYears(18).isAfter(java.time.LocalDate.now());
            }
            privacyService.registrarConsentimiento(officialId, actual.getId(), esMenor, request.acudienteNombre(), "REGISTRO_INICIAL");
        }
        // Auditar el registro usando el ID del nuevo usuario (no hay sesión activa aún)
        auditoriaService.registrar(officialId, "CREACION",
                "Usuario registrado: correo=" + request.correo() + ", id=" + officialId);
    }

    private void createUserInKeycloak(RegisterRequestDTO request, UUID dbId) {
        UserRepresentation userRepresentation = new UserRepresentation();
        userRepresentation.setUsername(request.correo());
        userRepresentation.setFirstName(request.nombres());
        userRepresentation.setLastName(request.apellidos());
        userRepresentation.setEmail(request.correo());
        userRepresentation.setEnabled(true);
        userRepresentation.setEmailVerified(true);
        
        // Atributos iniciales
        userRepresentation.singleAttribute("identificacion", request.identificacion());
        userRepresentation.singleAttribute("ID", dbId.toString());
        userRepresentation.singleAttribute("id", dbId.toString());
        userRepresentation.singleAttribute("ss-id", dbId.toString());
        
        if (request.idEntidadEducativa() != null) {
            userRepresentation.singleAttribute("id_ent_edu", request.idEntidadEducativa().toString());
            userRepresentation.singleAttribute("ss-id-ent-edu", request.idEntidadEducativa().toString());
        }

        if (request.idEntidadSs() != null) {
            userRepresentation.singleAttribute("id_ent_ss", request.idEntidadSs().toString());
            userRepresentation.singleAttribute("ss-id-ent-edu", request.idEntidadSs().toString());
        }

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();

        try (Response response = usersResource.create(userRepresentation)) {
            if (response.getStatus() == 201) {
                String location = response.getHeaderString("Location");
                String keycloakIdStr = location.substring(location.lastIndexOf("/") + 1);

                org.keycloak.admin.client.resource.UserResource userResource = usersResource.get(keycloakIdStr);

                // Forzar actualización de atributos por si Keycloak los ignoró en la creación
                UserRepresentation createdUser = userResource.toRepresentation();
                if (createdUser.getAttributes() == null) {
                    createdUser.setAttributes(new java.util.HashMap<>());
                }
                createdUser.singleAttribute("identificacion", request.identificacion());
                createdUser.singleAttribute("ID", dbId.toString());
                createdUser.singleAttribute("id", dbId.toString());
                createdUser.singleAttribute("ss-id", dbId.toString());
                userResource.update(createdUser);

                CredentialRepresentation credential = new CredentialRepresentation();
                credential.setType(CredentialRepresentation.PASSWORD);
                credential.setValue(request.clave());
                credential.setTemporary(false);
                
                userResource.resetPassword(credential);
                
                try {
                    String roleName = "Estudiante";
                    if (request.idEntidadSs() != null) {
                        roleName = "Entidad";
                    } else if (request.idGrado() == null && request.idEntidadEducativa() != null) {
                        roleName = "Coordinador";
                    }
                    RoleRepresentation userRole = keycloakAdminClient.realm(realm).roles().get(roleName).toRepresentation();
                    userResource.roles().realmLevel().add(java.util.List.of(userRole));
                } catch (Exception e) {
                    log.error("Error al asignar rol predeterminado: {}", e.getMessage());
                }
                
            } else if (response.getStatus() == 409) {
                throw new BadRequestException("El correo ya existe en el sistema de autenticación.");
            } else {
                throw new RuntimeException("Error al crear usuario en Keycloak. Status: " + response.getStatus());
            }
        }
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

        String codigo = String.format("%06d", new java.util.Random().nextInt(999999));
        
        tokenRepository.deleteByCorreo(correoLimpio);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(codigo)
                .correo(correoLimpio)
                .fechaExpiracion(java.time.LocalDateTime.now().plusMinutes(tokenExpiry))
                .build();
        
        tokenRepository.save(resetToken);
        emailService.enviarCodigoRecuperacion(correoLimpio, codigo);
    }

    @Transactional
    public void resetPassword(String token, String nuevaClave) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Código de verificación inválido o expirado."));

        if (resetToken.estaExpirado()) {
            tokenRepository.delete(resetToken);
            throw new IllegalArgumentException("El código de verificación ha expirado.");
        }

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();
        List<UserRepresentation> users = usersResource.searchByEmail(resetToken.getCorreo(), true);

        if (users.isEmpty()) {
            throw new RuntimeException("No se encontró el usuario en el sistema de autenticación.");
        }

        UserRepresentation user = users.get(0);
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(nuevaClave);
        credential.setTemporary(false);

        usersResource.get(user.getId()).resetPassword(credential);
        
        tokenRepository.delete(resetToken);
    }
}
