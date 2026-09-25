package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.model.Departamento;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.model.OfertaEntidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import com.mgj.servicio_social.repository.DepartamentoRepository;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.MunicipioRepository;
import com.mgj.servicio_social.repository.OfertaEntidadRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@DisplayName("DashboardEntidadController - Integration Tests")
class DashboardEntidadControllerTest {

    private static final UUID ENTIDAD_USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID ESTUDIANTE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private MockMvc mockMvc;
    private UUID entidadAId;
    private UUID entidadBId;
    private UUID ofertaBId;

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DepartamentoRepository departamentoRepository;

    @Autowired
    private MunicipioRepository municipioRepository;

    @Autowired
    private EntidadRepository entidadRepository;

    @Autowired
    private TipoIdentificacionRepository tipoIdentificacionRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private OfertaEntidadRepository ofertaRepository;

    @Autowired
    private PostulacionEstudianteRepository postulacionRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        DashboardGraph graph = createGraph();
        entidadAId = graph.entidadA().getId();
        entidadBId = graph.entidadB().getId();
        ofertaBId = graph.ofertaB().getId();
    }

    @AfterEach
    void tearDown() {
        postulacionRepository.deleteAll();
        ofertaRepository.deleteAll();
        usuarioRepository.deleteAll();
        tipoIdentificacionRepository.deleteAll();
        entidadRepository.deleteAll();
        municipioRepository.deleteAll();
        departamentoRepository.deleteAll();
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - own entity returns 200")
    void resumen_entidadPropia() throws Exception {
        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .with(bearer(ENTIDAD_USER_ID, "ROLE_Entidad")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPostulacionesPendientes").value(0))
                .andExpect(jsonPath("$.resumenPorColegio").isArray());
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - no offers returns empty summary")
    void resumen_entidadVacia() throws Exception {
        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .param("entidadId", entidadAId.toString())
                        .with(bearer(ENTIDAD_USER_ID, "ROLE_Entidad")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalActividadesPorAprobar").value(0))
                .andExpect(jsonPath("$.resumenPorColegio.length()").value(0));
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - pending applications are counted")
    void resumen_postulacionesPendientes() throws Exception {
        postulacionRepository.save(PostulacionEstudiante.builder()
                .estado(false)
                .rechazado(false)
                .estudiante(usuarioRepository.getReferenceById(ESTUDIANTE_ID))
                .ofertaEntidad(ofertaRepository.getReferenceById(ofertaBId))
                .build());

        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .param("entidadId", entidadBId.toString())
                        .with(bearer(ENTIDAD_USER_ID, "ROLE_Entidad")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPostulacionesPendientes").value(1));
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - Estudiante is denied")
    void resumen_rolNoAutorizado() throws Exception {
        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .with(bearer(ESTUDIANTE_ID, "ROLE_Estudiante")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - malformed entidadId returns 400")
    void resumen_entidadIdInvalido() throws Exception {
        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .param("entidadId", "no-es-uuid")
                        .with(bearer(ENTIDAD_USER_ID, "ROLE_Entidad")))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - entity user can request another entity today, should be forbidden")
    void resumen_entidadAjena() throws Exception {
        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .param("entidadId", entidadBId.toString())
                        .with(bearer(ENTIDAD_USER_ID, "ROLE_Entidad")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("[GET] /api/dashboard/entidad/resumen - spoofed id_ent_ss claim is ignored, DB entidadSs wins")
    void resumen_ignoraClaimSpoofeadoYUsaDB() throws Exception {
        postulacionRepository.save(PostulacionEstudiante.builder()
                .estado(false)
                .rechazado(false)
                .estudiante(usuarioRepository.getReferenceById(ESTUDIANTE_ID))
                .ofertaEntidad(ofertaRepository.getReferenceById(ofertaBId))
                .build());

        mockMvc.perform(get("/api/dashboard/entidad/resumen")
                        .with(bearerSpoofeado(ENTIDAD_USER_ID, "ROLE_Entidad", entidadBId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPostulacionesPendientes").value(0));
    }

    private RequestPostProcessor bearer(UUID userId, String role) {
        return bearer(buildJwt(userId, role, null));
    }

    private RequestPostProcessor bearerSpoofeado(UUID userId, String role, UUID entidadIdSpoofeado) {
        return bearer(buildJwt(userId, role, entidadIdSpoofeado));
    }

    private Jwt buildJwt(UUID userId, String role, UUID entidadIdSpoofeado) {
        Jwt.Builder jwtBuilder = Jwt.withTokenValue("dashboard-entidad-token")
                .header("alg", "RS256")
                .claim("ss-id", userId.toString())
                .claim("preferred_username", "entidad@example.com")
                .claim("email", "entidad@example.com")
                .claim("sub", userId.toString())
                .claim("realm_access", Map.of("roles", List.of(role.replaceFirst("^ROLE_", ""))));
        if (entidadIdSpoofeado != null) {
            jwtBuilder.claim("id_ent_ss", entidadIdSpoofeado.toString());
        }
        return jwtBuilder.build();
    }

    private RequestPostProcessor bearer(Jwt jwt) {
        when(jwtDecoder.decode(anyString())).thenReturn(jwt);
        return request -> {
            request.addHeader("Authorization", "Bearer dashboard-entidad-token");
            return request;
        };
    }

    private DashboardGraph createGraph() {
        Departamento departamento = departamentoRepository.save(
                Departamento.builder().nombre("Dpto Dashboard Entidad Test").build());
        Municipio municipio = municipioRepository.save(
                Municipio.builder().nombre("Municipio Dashboard Entidad Test").departamento(departamento).build());
        Entidad entidadA = saveEntidad("Entidad Receptora Dashboard A", "123456781", municipio);
        Entidad entidadB = saveEntidad("Entidad Receptora Dashboard B", "123456782", municipio);
        TipoIdentificacion tipo = tipoIdentificacionRepository.save(
                TipoIdentificacion.builder().tipo("CEDULA").build());

        usuarioRepository.save(Usuario.builder()
                .id(ENTIDAD_USER_ID).identificacion("1000000031").tipoIdentificacion(tipo)
                .nombres("Usuario").apellidos("Entidad").correo("entidad@example.com")
                .telefono("5550000").direccion("Calle Dashboard").genero("F").activo(true)
                .entidadSs(entidadA).build());
        Usuario estudiante = usuarioRepository.save(Usuario.builder()
                .id(ESTUDIANTE_ID).identificacion("1000000032").tipoIdentificacion(tipo)
                .nombres("Estudiante").apellidos("Dashboard").correo("estudiante.dashboard@example.com")
                .telefono("5550001").direccion("Calle Dashboard").genero("F").activo(true).build());
        OfertaEntidad ofertaB = ofertaRepository.save(OfertaEntidad.builder()
                .nombre("Oferta Dashboard B").descripcion("Oferta de prueba")
                .fechaInicio(LocalDateTime.now().minusDays(1)).fechaFin(LocalDateTime.now().plusDays(30))
                .cupos(10).entidad(entidadB).build());
        return new DashboardGraph(entidadA, entidadB, ofertaB, estudiante);
    }

    private Entidad saveEntidad(String nombre, String nit, Municipio municipio) {
        return entidadRepository.save(Entidad.builder()
                .nit(nit).nombre(nombre).direccion("Calle Dashboard").telefono("5551234")
                .caracter("Academica").tipo("Publica").activo(true).estado(EstadoEntidad.ACTIVA)
                .representanteLegal("Representante Dashboard").municipio(municipio).build());
    }

    private record DashboardGraph(Entidad entidadA, Entidad entidadB,
                                  OfertaEntidad ofertaB, Usuario estudiante) {
    }
}