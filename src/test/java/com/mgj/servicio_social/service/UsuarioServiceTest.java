package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.usuarioDTO.UsuarioResponseDTO;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioUpdateRequest;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.EntidadRepository;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private TipoIdentificacionRepository tipoIdentificacionRepository;

    @Mock
    private EntidadRepository entidadRepository;

    @Mock
    private GradoRepository gradoRepository;

    @Mock
    private AuditoriaService auditoriaService;

    @InjectMocks
    private UsuarioService usuarioService;

    private UUID id;
    private Usuario existing;
    private TipoIdentificacion tipoTitulo;
    private Entidad liceo;
    private Entidad fundacion;
    private Grado grado;

    @BeforeEach
    void setUp() {
        id = UUID.randomUUID();
        tipoTitulo = TipoIdentificacion.builder()
                .id(UUID.randomUUID())
                .tipo("Tarjeta de identidad")
                .build();
        liceo = Entidad.builder()
                .id(UUID.randomUUID())
                .nombre("Liceo San José")
                .build();
        fundacion = Entidad.builder()
                .id(UUID.randomUUID())
                .nombre("Fundación Amparo")
                .build();
        grado = Grado.builder()
                .id(UUID.randomUUID())
                .nombre("Décimo 1")
                .entidadEducativa(liceo)
                .build();
        existing = Usuario.builder()
                .id(id)
                .identificacion("109876")
                .tipoIdentificacion(tipoTitulo)
                .nombres("Ana")
                .apellidos("Gómez")
                .correo("ana@test.com")
                .telefono("3001002003")
                .direccion("Calle 1")
                .entidadEducativa(liceo)
                .entidadSs(null)
                .grado(grado)
                .activo(true)
                .build();
    }

    @Test
    void update_changedScalarFields_shouldSaveAuditableChanges() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(usuarioRepository.save(existing)).thenReturn(existing);

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                "109877", null, "Ana María", "Gómez Ruiz", null, "3009998877", "Carrera 9", null, null, null, true);

        UsuarioResponseDTO result = usuarioService.update(id, request);

        assertEquals("109877", existing.getIdentificacion());
        assertEquals("Ana María", existing.getNombres());
        assertEquals("Gómez Ruiz", existing.getApellidos());
        assertEquals("3009998877", existing.getTelefono());
        assertEquals("Carrera 9", existing.getDireccion());
        assertEquals("109877", result.identificacion());
        verify(usuarioRepository).save(existing);
        ArgumentCaptor<UUID> actor = ArgumentCaptor.forClass(UUID.class);
        ArgumentCaptor<String> tipo = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> cambio = ArgumentCaptor.forClass(String.class);
        verify(auditoriaService).registrar(actor.capture(), tipo.capture(), cambio.capture());
        assertEquals("EDICION", tipo.getValue());
        assertTrue(cambio.getValue().contains("identificacion: '109876'->'109877'"));
        assertTrue(cambio.getValue().contains("nombres: 'Ana'->'Ana María'"));
    }

    @Test
    void update_noChanges_shouldSkipSaveAndAudit() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                "109876", null, "Ana", "Gómez", null, "3001002003", "Calle 1", null, null, null, true);

        UsuarioResponseDTO result = usuarioService.update(id, request);

        verify(usuarioRepository, never()).save(any());
        verify(auditoriaService, never()).registrar(any(), any(), any());
        assertEquals("Ana", result.nombres());
    }

    @Test
    void update_nullFields_shouldKeepEntityUntouched() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(usuarioRepository.save(existing)).thenReturn(existing);

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, "NuevoNombre", null, null, null, null, null, null, null, null);

        usuarioService.update(id, request);

        assertEquals("NuevoNombre", existing.getNombres());
        assertEquals("109876", existing.getIdentificacion());
        assertEquals("3001002003", existing.getTelefono());
        assertEquals("Calle 1", existing.getDireccion());
        assertEquals(liceo, existing.getEntidadEducativa());
        assertEquals(grado, existing.getGrado());
    }

    @Test
    void update_duplicateCorreo_shouldRejectWithoutMutation() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(usuarioRepository.existsByCorreo("otro@test.com")).thenReturn(true);

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, null, null, "otro@test.com", null, null, null, null, null, null);

        assertThrows(BadRequestException.class, () -> usuarioService.update(id, request));

        verify(usuarioRepository, never()).save(any());
        verify(auditoriaService, never()).registrar(any(), any(), any());
        assertEquals("ana@test.com", existing.getCorreo());
    }

    @Test
    void update_sameCorreoIgnoringCase_shouldNotTriggerDuplicateGuard() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(usuarioRepository.save(existing)).thenReturn(existing);

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, "Ana", "Gómez", "ANA@TEST.COM", null, null, null, null, null, true);

        usuarioService.update(id, request);

        verify(usuarioRepository, never()).existsByCorreo(any());
        verify(usuarioRepository).save(existing);
    }

    @Test
    void update_entidadSsResolvedFromUuid_shouldSetAndAudit() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(entidadRepository.findById(fundacion.getId())).thenReturn(Optional.of(fundacion));
        when(usuarioRepository.save(existing)).thenReturn(existing);

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, null, null, null, null, null, null, fundacion.getId(), null, null);

        usuarioService.update(id, request);

        assertEquals(fundacion, existing.getEntidadSs());
        ArgumentCaptor<String> cambio = ArgumentCaptor.forClass(String.class);
        verify(auditoriaService).registrar(any(), any(), cambio.capture());
        assertTrue(cambio.getValue().contains("entidadSs: 'null'->'Fundación Amparo'"));
    }

    @Test
    void update_sameAssociationValue_shouldBeTreatedAsNoChange() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(entidadRepository.findById(liceo.getId())).thenReturn(Optional.of(liceo));

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, null, null, null, null, null, liceo.getId(), null, null, null);

        usuarioService.update(id, request);

        verify(usuarioRepository, never()).save(any());
        verify(auditoriaService, never()).registrar(any(), any(), any());
    }

    @Test
    void update_allFieldsChanged_shouldAuditEveryChange() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        Entidad otraEntidad = Entidad.builder().id(UUID.randomUUID()).nombre("Otra Fundación").build();
        TipoIdentificacion cedula = TipoIdentificacion.builder()
                .id(UUID.randomUUID())
                .tipo("Cédula de ciudadanía")
                .build();
        Grado onceA = Grado.builder().id(UUID.randomUUID()).nombre("Once A").entidadEducativa(fundacion).build();
        when(tipoIdentificacionRepository.findById(cedula.getId())).thenReturn(Optional.of(cedula));
        when(entidadRepository.findById(fundacion.getId())).thenReturn(Optional.of(fundacion));
        when(entidadRepository.findById(otraEntidad.getId())).thenReturn(Optional.of(otraEntidad));
        when(gradoRepository.findById(onceA.getId())).thenReturn(Optional.of(onceA));
        when(usuarioRepository.save(existing)).thenReturn(existing);

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                "110000", cedula.getId(), "Luis", "Pérez", "luis@test.com", "3111111111", "Av 5",
                fundacion.getId(), otraEntidad.getId(), onceA.getId(), false);

        usuarioService.update(id, request);

        ArgumentCaptor<String> cambio = ArgumentCaptor.forClass(String.class);
        verify(auditoriaService).registrar(any(), any(), cambio.capture());
        for (String label : List.of("identificacion", "tipoIdentificacion", "nombres", "apellidos", "correo",
                "telefono", "direccion", "entidadEducativa", "entidadSs", "grado", "activo")) {
            assertTrue(cambio.getValue().contains(label), "audit debe incluir " + label);
        }
        assertEquals("Luis", existing.getNombres());
        assertEquals("luis@test.com", existing.getCorreo());
        assertFalse(existing.getActivo());
    }

    @Test
    void update_missingUser_shouldThrowResourceNotFound() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.empty());

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, "Nuevo", null, null, null, null, null, null, null, null);

        assertThrows(ResourceNotFoundException.class, () -> usuarioService.update(id, request));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void update_unknownEntidadUuid_shouldThrowResourceNotFound() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(existing));
        when(entidadRepository.findById(any())).thenReturn(Optional.empty());

        UsuarioUpdateRequest request = new UsuarioUpdateRequest(
                null, null, null, null, null, null, null, null, UUID.randomUUID(), null, null);

        assertThrows(ResourceNotFoundException.class, () -> usuarioService.update(id, request));
        verify(usuarioRepository, never()).save(any());
    }
}