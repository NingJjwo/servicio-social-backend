package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final Keycloak keycloakAdminClient;
    private final UsuarioRepository usuarioRepository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final EntidadRepository entidadRepository;

    @Value("${keycloak.realm}")
    private String realm;

    @Transactional
    public void register(RegisterRequestDTO request) {

        if (usuarioRepository.existsByCorreo(request.correo())) {
            throw new IllegalArgumentException("Ya existe un usuario registrado con el correo: " + request.correo());
        }

        TipoIdentificacion tipoIdentificacion = tipoIdentificacionRepository
                .findById(request.idTipoIdentificacion())
                .orElseThrow(() -> new IllegalArgumentException("Tipo de identificación no encontrado"));

        Entidad entidadEducativa = entidadRepository
                .findById(request.idEntidadEducativa())
                .orElseThrow(() -> new IllegalArgumentException("Entidad educativa no encontrada"));

        Entidad entidadSs = entidadRepository
                .findById(request.idEntidadSs())
                .orElseThrow(() -> new IllegalArgumentException("Entidad de servicio social no encontrada"));

        Usuario usuario = Usuario.builder()
                .identificacion(request.identificacion())
                .tipoIdentificacion(tipoIdentificacion)
                .nombres(request.nombres())
                .apellidos(request.apellidos())
                .telefono(request.telefono())
                .direccion(request.direccion())
                .correo(request.correo())
                .entidadEducativa(entidadEducativa)
                .entidadSs(entidadSs)
                .activo(true)
                .id(java.util.UUID.randomUUID())
                .build();

        createUserInKeycloak(request, usuario);

        usuarioRepository.save(usuario);
        log.info("Usuario '{}' registrado exitosamente en la base de datos.", request.correo());
    }

    private String createUserInKeycloak(RegisterRequestDTO request, Usuario usuario) {

        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(request.clave());
        credential.setTemporary(false);

        UserRepresentation userRepresentation = new UserRepresentation();
        userRepresentation.setUsername(request.correo());
        userRepresentation.setFirstName(request.nombres());
        userRepresentation.setLastName(request.apellidos());
        userRepresentation.setEmail(request.correo());
        userRepresentation.setId(usuario.getId().toString());
        userRepresentation.setEnabled(true);
        userRepresentation.setEmailVerified(true);
        userRepresentation.setCredentials(List.of(credential));
        
        userRepresentation.setAttributes(java.util.Map.of(
            "id", List.of(usuario.getId().toString())
        ));

        UsersResource usersResource = keycloakAdminClient.realm(realm).users();

        try (Response response = usersResource.create(userRepresentation)) {
            if (response.getStatus() == 201) {
                String location = response.getHeaderString("Location");
                return location.substring(location.lastIndexOf("/") + 1);
            } else if (response.getStatus() == 409) {
                throw new IllegalArgumentException("El correo ya existe en el sistema de autenticación.");
            } else {
                throw new RuntimeException("Error al crear usuario en Keycloak. Status: " + response.getStatus());
            }
        }
    }
}