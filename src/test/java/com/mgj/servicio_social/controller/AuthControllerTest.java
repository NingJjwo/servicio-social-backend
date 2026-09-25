package com.mgj.servicio_social.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mgj.servicio_social.dto.ForgotPasswordRequestDTO;
import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.dto.ResetPasswordRequestDTO;
import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.model.PasswordResetToken;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import com.mgj.servicio_social.repository.DepartamentoRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.repository.MunicipioRepository;
import com.mgj.servicio_social.repository.PasswordResetTokenRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.EmailService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.resource.RealmResource;
import org.keycloak.admin.client.resource.RoleMappingResource;
import org.keycloak.admin.client.resource.RoleResource;
import org.keycloak.admin.client.resource.RoleScopeResource;
import org.keycloak.admin.client.resource.RolesResource;
import org.keycloak.admin.client.resource.UserResource;
import org.keycloak.admin.client.resource.UsersResource;
import org.keycloak.representations.idm.RoleRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("AuthController - Integration Tests")
class AuthControllerTest {

    private static final String PRODUCTO = "album-blackpink";

    private MockMvc mockMvc;

    private UUID tipoId;

    private UUID entidadEducativaId;

    private UUID entidadSsId;

    private UUID gradoId;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TipoIdentificacionRepository tipoIdentificacionRepository;

    @Autowired
    private EntidadRepository entidadRepository;

    @Autowired
    private MunicipioRepository municipioRepository;

    @Autowired
    private DepartamentoRepository departamentoRepository;

    @Autowired
    private GradoRepository gradoRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @MockitoBean
    private Keycloak keycloakAdminClient;

    @MockitoBean
    private EmailService emailService;

    private RealmResource realm;

    private UsersResource usersResource;

    private UserResource userResource;

    private RolesResource rolesResource;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        setupKeycloakMocks();

        TipoIdentificacion tipo = tipoIdentificacionRepository.save(
                TipoIdentificacion.builder().tipo("CÉDULA").build());
        tipoId = tipo.getId();

        entidadEducativaId = createEntidad("123456780", "Entidad Educativa Test").getId();
        entidadSsId = createEntidad("987654321", "Entidad SS Test").getId();
        gradoId = gradoRepository.save(Grado.builder()
                .nombre("Primero BGU")
                .entidadEducativa(entidadRepository.getReferenceById(entidadEducativaId))
                .build()).getId();
    }

    @AfterEach
    void tearDown() {
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
        gradoRepository.deleteAll();
        tipoIdentificacionRepository.deleteAll();
        entidadRepository.deleteAll();
        municipioRepository.deleteAll();
        departamentoRepository.deleteAll();
    }

    @Test
    @DisplayName("[POST] /api/auth/register - 1-char password accepted today (should be 400)")
    void register_shortClaveAccepted() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", tipoId, "Jisoo", "Kim", "5550000", "Calle 1",
                "jisoo@example.com", "a", "F",
                gradoId, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/register - public registration with entidadEducativa and no grado assigns Coordinador role today (should be Estudiante)")
    void register_publicEndpointAssignsCoordinador() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000009", tipoId, "Nombres", "Apellidos", "5550000", "Calle 1",
                "killa@example.com", "Password123", "F",
                null, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(rolesResource).get("Estudiante");
    }

    @Test
    @DisplayName("[POST] /api/auth/register - valid student input returns 201 and persists the user")
    void register_validStudent() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mensaje").value(
                        "Usuario registrado exitosamente con el correo: jisoo@example.com"));

        org.assertj.core.api.Assertions.assertThat(usuarioRepository.count()).isEqualTo(1);
        org.assertj.core.api.Assertions.assertThat(usuarioRepository.findAll().get(0).getCorreo())
                .isEqualTo("jisoo@example.com");
    }

    @Test
    @DisplayName("[POST] /api/auth/register - duplicate correo in different case rejected with 400")
    void register_duplicateCorreoDiferenteCaso() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated());

        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", tipoId, "Jisoo", "Kim", "5550000", "Calle 1",
                "JISOO@EXAMPLE.COM", "Password123", "F",
                gradoId, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        org.assertj.core.api.Assertions.assertThat(usuarioRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("[POST] /api/auth/register - user with idEntidadSs gets Entidad role even with grado")
    void register_conEntidadSs_asignaRolEntidad() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000010", tipoId, "Nombres", "Apellidos", "5550000", "Calle 1",
                "entidad-ss@example.com", "Password123", "F",
                gradoId, entidadEducativaId, entidadSsId, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(rolesResource).get("Entidad");
    }

    @Test
    @DisplayName("[POST] /api/auth/register - user without grado but with entidadEducativa gets Coordinador role")
    void register_sinGradoConEntidadEducativa_asignaRolCoordinador() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000011", tipoId, "Nombres", "Apellidos", "5550000", "Calle 1",
                "coordinador@example.com", "Password123", "F",
                null, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(rolesResource).get("Coordinador");
    }

    @Test
    @DisplayName("[POST] /api/auth/register - malformed email rejected with 400")
    void register_invalidEmail() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", tipoId, "Jisoo", "Kim", "5550000", "Calle 1",
                "no-es-un-correo", "Password123", "F",
                gradoId, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/register - blank clave rejected with 400")
    void register_blankClave() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", tipoId, "Jisoo", "Kim", "5550000", "Calle 1",
                "jisoo@example.com", " ", "F",
                gradoId, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/register - duplicate correo rejected with 400")
    void register_duplicateCorreo() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/register - nonexistent idTipoIdentificacion returns 404")
    void register_nonexistentTipo() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", UUID.randomUUID(), "Jisoo", "Kim", "5550000", "Calle 1",
                "jisoo@example.com", "Password123", "F",
                gradoId, entidadEducativaId, null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[POST] /api/auth/register - nonexistent idEntidadEducativa returns 404")
    void register_nonexistentEntidadEducativa() throws Exception {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", tipoId, "Jisoo", "Kim", "5550000", "Calle 1",
                "jisoo@example.com", "Password123", "F",
                gradoId, UUID.randomUUID(), null, null, null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("[POST] /api/auth/forgot-password - blank correo rejected with 400")
    void forgot_blankCorreo() throws Exception {
        ForgotPasswordRequestDTO request = new ForgotPasswordRequestDTO(" ");

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/forgot-password - malformed correo rejected with 400")
    void forgot_invalidCorreo() throws Exception {
        ForgotPasswordRequestDTO request = new ForgotPasswordRequestDTO("correo-mal");

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/forgot-password - unregistered correo returns generic 200 without token or email")
    void forgot_unregisteredCorreo() throws Exception {
        when(usersResource.searchByEmail(eq("ghost@example.com"), eq(true))).thenReturn(List.of());

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequestDTO("ghost@example.com"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value(
                        "Si el correo está registrado, recibirás un código de verificación."));

        org.assertj.core.api.Assertions.assertThat(tokenRepository.count()).isZero();
        verify(emailService, never()).enviarCodigoRecuperacion(anyString(), anyString());
    }

    @Test
    @DisplayName("[POST] /api/auth/forgot-password - registered correo returns 200 and stores a 6-digit token")
    void forgot_registeredCorreo() throws Exception {
        UserRepresentation kcUser = new UserRepresentation();
        kcUser.setId("kc-user-1");
        when(usersResource.searchByEmail(eq("jisoo@example.com"), eq(true))).thenReturn(List.of(kcUser));

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequestDTO("jisoo@example.com"))))
                .andExpect(status().isOk());

        org.assertj.core.api.Assertions.assertThat(tokenRepository.findAll()).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(tokenRepository.findAll().get(0).getToken())
                .matches("\\d{6}");
        verify(emailService).enviarCodigoRecuperacion(eq("jisoo@example.com"), anyString());
    }

    @Test
    @DisplayName("[POST] /api/auth/reset-password - nonexistent token rejected with 400")
    void reset_invalidToken() throws Exception {
        ResetPasswordRequestDTO request = new ResetPasswordRequestDTO("999999", "NuevaClave1");

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[POST] /api/auth/reset-password - expired token rejected with 400 and deleted")
    void reset_expiredToken() throws Exception {
        saveToken("123456", "jisoo@example.com", LocalDateTime.now().minusMinutes(5));

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequestDTO("123456", "NuevaClave1"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("El código de verificación ha expirado."));

        org.assertj.core.api.Assertions.assertThat(tokenRepository.count()).isZero();
    }

    @Test
    @DisplayName("[POST] /api/auth/reset-password - valid token resets password in Keycloak and deletes the token")
    void reset_validToken() throws Exception {
        saveToken("123456", "jisoo@example.com", LocalDateTime.now().plusMinutes(10));
        UserRepresentation kcUser = new UserRepresentation();
        kcUser.setId("kc-user-1");
        when(usersResource.searchByEmail(eq("jisoo@example.com"), eq(true))).thenReturn(List.of(kcUser));

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequestDTO("123456", "NuevaClave1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value("Contraseña restablecida exitosamente."));

        org.assertj.core.api.Assertions.assertThat(tokenRepository.count()).isZero();
        verify(usersResource).get("kc-user-1");
    }

    @Test
    @DisplayName("[POST] /api/auth/reset-password - short nuevaClave rejected with 400")
    void reset_shortClave() throws Exception {
        ResetPasswordRequestDTO request = new ResetPasswordRequestDTO("123456", "corta");

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    private void setupKeycloakMocks() {
        realm = mock(RealmResource.class);
        usersResource = mock(UsersResource.class);
        userResource = mock(UserResource.class);
        rolesResource = mock(RolesResource.class);
        RoleMappingResource roleMapping = mock(RoleMappingResource.class);
        RoleScopeResource roleScope = mock(RoleScopeResource.class);
        UserRepresentation createdUser = new UserRepresentation();

        when(keycloakAdminClient.realm(anyString())).thenReturn(realm);
        when(realm.users()).thenReturn(usersResource);
        when(usersResource.create(any()))
                .thenReturn(jakarta.ws.rs.core.Response.created(
                        java.net.URI.create("http://keycloak.test/realms/ss/users/kc-user-1")).build());
        when(usersResource.get(anyString())).thenReturn(userResource);
        when(userResource.toRepresentation()).thenReturn(createdUser);
        when(usersResource.searchByEmail(anyString(), anyBoolean())).thenReturn(List.of());
        when(realm.roles()).thenReturn(rolesResource);
        when(rolesResource.get(anyString())).thenAnswer(invocation -> {
            RoleResource roleResource = mock(RoleResource.class);
            when(roleResource.toRepresentation()).thenReturn(new RoleRepresentation());
            return roleResource;
        });
        when(roleMapping.realmLevel()).thenReturn(roleScope);
        when(userResource.roles()).thenReturn(roleMapping);
    }

    private Entidad createEntidad(String nit, String nombre) {
        Departamento dpto = departamentoRepository.save(
                Departamento.builder().nombre("Dpto " + nombre).build());
        Municipio municipio = municipioRepository.save(
                Municipio.builder().nombre("Municipio " + nombre).departamento(dpto).build());
        return entidadRepository.save(Entidad.builder()
                .nit(nit)
                .nombre(nombre)
                .direccion("Calle 10")
                .telefono("5550001")
                .caracter("Academica")
                .tipo("Publica")
                .activo(true)
                .estado(EstadoEntidad.ACTIVA)
                .municipio(municipio)
                .build());
    }

    private void saveToken(String token, String correo, LocalDateTime expiracion) {
        tokenRepository.save(PasswordResetToken.builder()
                .token(token)
                .correo(correo)
                .fechaExpiracion(expiracion)
                .build());
    }

    private RegisterRequestDTO validRequest() {
        return new RegisterRequestDTO(
                "1000000008", tipoId, "Jisoo", "Kim", "5550000", "Calle 1",
                "jisoo@example.com", "Password123", "F",
                gradoId, entidadEducativaId, null, null, null, null);
    }
}