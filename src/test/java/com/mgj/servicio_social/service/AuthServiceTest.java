package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.repository.UsuarioRepository;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private Keycloak keycloakAdminClient;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TipoIdentificacionRepository tipoIdentificacionRepository;

    @Mock
    private EntidadRepository entidadRepository;

    @Mock
    private RealmResource realmResource;

    @Mock
    private UsersResource usersResource;

    @Mock
    private Response response;

    @Mock
    private com.mgj.servicio_social.service.AuditoriaService auditoriaService;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "realm", "servicio-social-realm");
    }

    @Test
    void register_withValidData_shouldSaveUser() {
        
        UUID tipoId = UUID.randomUUID();
        UUID entidadId = UUID.randomUUID();
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1234567890", tipoId, "John", "Doe", "555", "Dir",
                "test@test.com", "pass", "M", null, entidadId, null, null, null, null
        );

        TipoIdentificacion tipo = new TipoIdentificacion();
        Entidad entidad = new Entidad();

        when(usuarioRepository.existsByCorreo(anyString())).thenReturn(false);
        when(tipoIdentificacionRepository.findById(tipoId)).thenReturn(Optional.of(tipo));
        when(entidadRepository.findById(entidadId)).thenReturn(Optional.of(entidad));

        when(keycloakAdminClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(201);
        when(response.getHeaderString("Location")).thenReturn("http://keycloak/url/to/user/uuid-1234");
        
        UserResource userResource = mock(UserResource.class);
        when(usersResource.get(anyString())).thenReturn(userResource);
        doNothing().when(userResource).resetPassword(any(CredentialRepresentation.class));

        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArguments()[0]);

        org.keycloak.representations.idm.UserRepresentation createdUserRep = new org.keycloak.representations.idm.UserRepresentation();
        when(userResource.toRepresentation()).thenReturn(createdUserRep);
        doNothing().when(auditoriaService).registrar(any(UUID.class), anyString(), anyString());

        authService.register(request);


        verify(usuarioRepository).save(any(Usuario.class));
        verify(usersResource).create(any(UserRepresentation.class));
    }

    @Test
    void register_withExistingEmail_shouldThrowException() {

        RegisterRequestDTO request = new RegisterRequestDTO(
                "123", UUID.randomUUID(), "John", "Doe", "555", "Dir",
                "test@test.com", "pass", "M", null, null, null, null, null, null
        );

        when(usuarioRepository.existsByCorreo(anyString())).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(request),
                "Expected to throw when email already exists in DB");
        
        verify(usersResource, never()).create(any());
    }

    @Test
    void register_whenKeycloakReturns409_shouldThrowException() {

        UUID tipoId = UUID.randomUUID();
        RegisterRequestDTO request = new RegisterRequestDTO(
                "123", tipoId, "John", "Doe", "555", "Dir",
                "test@test.com", "pass", "M", null, null, null, null, null, null
        );

        when(usuarioRepository.existsByCorreo(anyString())).thenReturn(false);
        when(tipoIdentificacionRepository.findById(tipoId)).thenReturn(Optional.of(new TipoIdentificacion()));

        when(keycloakAdminClient.realm(anyString())).thenReturn(realmResource);
        when(realmResource.users()).thenReturn(usersResource);
        when(usersResource.create(any(UserRepresentation.class))).thenReturn(response);
        when(response.getStatus()).thenReturn(409);

        assertThrows(BadRequestException.class, () -> authService.register(request),
                "Expected to throw when Keycloak returns 409 Conflict");
        
        verify(usuarioRepository, never()).save(any());
    }
}
