package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.estudianteimport.EstudianteImportResultadoDTO;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.EstudianteImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/coordinador/estudiantes")
@RequiredArgsConstructor
public class EstudianteImportController {

    private static final String EXCEL_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final EstudianteImportService estudianteImportService;
    private final UsuarioRepository usuarioRepository;

    @PostMapping(value = "/importar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('Coordinador', 'Admin')")
    public ResponseEntity<ModeloGenerico> importar(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam("archivo") MultipartFile archivo) {
        UUID entidadEduId = getEntidadEduId(jwt);
        EstudianteImportResultadoDTO resultado = estudianteImportService.importar(archivo, entidadEduId);
        return ResponseEntity.ok(GenericData.<EstudianteImportResultadoDTO>builder().data(resultado).build());
    }

    @GetMapping("/plantilla")
    public ResponseEntity<byte[]> plantilla() {
        byte[] contenido = estudianteImportService.generarPlantilla();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=plantilla_estudiantes.xlsx")
                .contentType(MediaType.parseMediaType(EXCEL_MEDIA_TYPE))
                .body(contenido);
    }

    private UUID getEntidadEduId(Jwt jwt) {
        if (jwt == null) {
            throw new BadRequestException("Token no proporcionado");
        }
        String idUsuarioStr = jwt.getClaimAsString("ss-id");
        if (idUsuarioStr == null || idUsuarioStr.isBlank()) {
            throw new BadRequestException("Token inválido: falta el claim ss-id");
        }
        try {
            UUID usuarioId = UUID.fromString(idUsuarioStr);
            Usuario usuario = usuarioRepository.findById(usuarioId)
                    .orElseThrow(() -> new BadRequestException("Usuario no encontrado en base de datos"));
            if (usuario.getEntidadEducativa() == null) {
                throw new BadRequestException("El usuario no tiene una institución educativa asignada");
            }
            return usuario.getEntidadEducativa().getId();
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Token inválido: formato de ss-id incorrecto");
        }
    }
}
