package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.anuncio.AnuncioRequest;
import com.mgj.servicio_social.dto.anuncio.AnuncioResponse;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.GenericResponse;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.enums.Audiencia;
import com.mgj.servicio_social.service.AnuncioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/anuncios")
@RequiredArgsConstructor
@Tag(name = "Anuncios Institucionales", description = "HUSSO-19: Gestión de comunicados segmentados")
public class AnuncioController {

    private final AnuncioService anuncioService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Obtener anuncios activos según el rol del usuario")
    public ResponseEntity<ModeloGenerico> getAnuncios(@AuthenticationPrincipal Jwt jwt) {
        UUID usuarioId = extraerUsuarioId(jwt);
        
        // Determinar audiencia según autoridades (roles mapeados por Spring Security)
        Audiencia audiencia = Audiencia.TODOS;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        
        if (auth != null && auth.getAuthorities() != null) {
            boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equalsIgnoreCase("ROLE_Admin"));
            boolean isCoordinador = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equalsIgnoreCase("ROLE_Coordinador"));
            boolean isEntidad = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equalsIgnoreCase("ROLE_Entidad"));
            boolean isEstudiante = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equalsIgnoreCase("ROLE_Estudiante"));
            
            if (isAdmin || isCoordinador) {
                // Para administradores/coordinadores, permitimos ver todo lo activo
                audiencia = null; 
            } else if (isEntidad) {
                // Primero Entidad, porque por jerarquía también son Estudiantes
                audiencia = Audiencia.ENTIDADES;
            } else if (isEstudiante) {
                audiencia = Audiencia.ESTUDIANTES;
            }
        }

        log.info("[HUSSO-19] Obteniendo anuncios para usuario={} con audiencia={}", usuarioId, audiencia);
        List<AnuncioResponse> anuncios = anuncioService.getAnunciosActivos(usuarioId, audiencia);
        return ResponseEntity.ok(GenericListData.<AnuncioResponse>builder().data(anuncios).build());
    }

    private UUID extraerUsuarioId(Jwt jwt) {
        if (jwt == null) return null;
        String ssId = jwt.getClaimAsString("ss-id");
        return ssId != null ? UUID.fromString(ssId) : null;
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Listado completo de anuncios para administración")
    public ResponseEntity<ModeloGenerico> getAllAnunciosAdmin() {
        List<AnuncioResponse> anuncios = anuncioService.getAllAnunciosAdmin();
        return ResponseEntity.ok(GenericListData.<AnuncioResponse>builder().data(anuncios).build());
    }

    @PostMapping
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Crear un nuevo anuncio")
    public ResponseEntity<ModeloGenerico> crearAnuncio(
            @Valid @RequestBody AnuncioRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        
        UUID creadorId = extraerUsuarioId(jwt);
        AnuncioResponse nuevo = anuncioService.crearAnuncio(request, creadorId);
        return ResponseEntity.ok(GenericData.<AnuncioResponse>builder().data(nuevo).build());
    }

    @PostMapping("/{id}/leer")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Marcar un anuncio como leído")
    public ResponseEntity<ModeloGenerico> marcarComoLeido(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        
        UUID usuarioId = extraerUsuarioId(jwt);
        anuncioService.marcarComoLeido(id, usuarioId);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Anuncio marcado como leído").build());
    }

    @PutMapping("/{id}/archivar")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Archivar un anuncio manualmente")
    public ResponseEntity<ModeloGenerico> archivar(@PathVariable UUID id) {
        anuncioService.archivarAnuncio(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Anuncio archivado correctamente").build());
    }

    @PutMapping("/{id}/desarchivar")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Desarchivar un anuncio manualmente")
    public ResponseEntity<ModeloGenerico> desarchivar(@PathVariable UUID id) {
        anuncioService.desarchivarAnuncio(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Anuncio desarchivado correctamente").build());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Actualizar un anuncio existente")
    public ResponseEntity<ModeloGenerico> actualizar(
            @PathVariable UUID id,
            @Valid @RequestBody AnuncioRequest request) {
        AnuncioResponse actualizado = anuncioService.actualizarAnuncio(id, request);
        return ResponseEntity.ok(GenericData.<AnuncioResponse>builder().data(actualizado).build());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('Coordinador')")
    @Operation(summary = "Eliminar un anuncio permanentemente")
    public ResponseEntity<ModeloGenerico> eliminar(@PathVariable UUID id) {
        anuncioService.eliminarAnuncio(id);
        return ResponseEntity.ok(GenericResponse.builder().mensaje("Anuncio eliminado correctamente").build());
    }
}
