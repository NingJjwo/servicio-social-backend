package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.anuncio.AnuncioRequest;
import com.mgj.servicio_social.dto.anuncio.AnuncioResponse;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Anuncio;
import com.mgj.servicio_social.model.AnuncioLectura;
import com.mgj.servicio_social.model.enums.Audiencia;
import com.mgj.servicio_social.repository.AnuncioLecturaRepository;
import com.mgj.servicio_social.repository.AnuncioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnuncioService {

    private final AnuncioRepository anuncioRepository;
    private final AnuncioLecturaRepository lecturaRepository;

    @Transactional(readOnly = true)
    public List<AnuncioResponse> getAnunciosActivos(UUID usuarioId, Audiencia audiencia) {
        LocalDateTime ahora = LocalDateTime.now();
        log.info("[HUSSO-19] Buscando anuncios activos para audiencia {} y fecha {}", audiencia, ahora);
        
        try {
            List<Anuncio> anuncios = anuncioRepository.findActiveAnnouncements(ahora, audiencia);
            log.info("[HUSSO-19] Encontrados {} anuncios activos en DB", anuncios.size());
            
            return anuncios.stream().map(a -> {
                boolean leido = false;
                if (usuarioId != null) {
                    leido = lecturaRepository.existsByIdAnuncioAndIdUsuario(a.getId(), usuarioId);
                }
                long totalLecturas = lecturaRepository.countLecturasByAnuncio(a.getId());
                return toResponse(a, leido, totalLecturas);
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("[HUSSO-19] Error al obtener anuncios activos: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public List<AnuncioResponse> getAllAnunciosAdmin() {
        log.info("[HUSSO-19] Buscando todos los anuncios para administración");
        try {
            List<Anuncio> anuncios = anuncioRepository.findAllByOrderByFechaCreacionDesc();
            log.info("[HUSSO-19] Encontrados {} anuncios en DB para admin", anuncios.size());
            return anuncios.stream()
                    .map(a -> {
                        long totalLecturas = lecturaRepository.countLecturasByAnuncio(a.getId());
                        return toResponse(a, false, totalLecturas);
                    })
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("[HUSSO-19] Error al obtener anuncios admin: {}", e.getMessage(), e);
            throw e;
        }
    }

    @Transactional
    public AnuncioResponse crearAnuncio(AnuncioRequest request, UUID creadorId) {
        Anuncio anuncio = Anuncio.builder()
                .titulo(request.titulo())
                .contenido(request.contenido())
                .fechaPublicacion(request.fechaPublicacion() != null ? request.fechaPublicacion() : LocalDateTime.now())
                .fechaExpiracion(request.fechaExpiracion())
                .urgente(request.urgente())
                .audiencia(request.audiencia() != null ? request.audiencia() : Audiencia.TODOS)
                .idCreador(creadorId)
                .build();
        
        Anuncio guardado = anuncioRepository.save(anuncio);
        log.info("Nuevo anuncio creado: {} por coordinador {}", guardado.getId(), creadorId);
        
        // Aquí se podría disparar una notificación push/correo si es urgente
        if (Boolean.TRUE.equals(guardado.getUrgente())) {
            enviarNotificacionUrgente(guardado);
        }
        
        return toResponse(guardado, false, 0);
    }

    @Transactional
    public void marcarComoLeido(UUID anuncioId, UUID usuarioId) {
        if (!anuncioRepository.existsById(anuncioId)) {
            throw new ResourceNotFoundException("Anuncio no encontrado: " + anuncioId);
        }
        
        if (!lecturaRepository.existsByIdAnuncioAndIdUsuario(anuncioId, usuarioId)) {
            AnuncioLectura lectura = AnuncioLectura.builder()
                    .idAnuncio(anuncioId)
                    .idUsuario(usuarioId)
                    .build();
            lecturaRepository.save(lectura);
            log.debug("Usuario {} marcó como leído el anuncio {}", usuarioId, anuncioId);
        }
    }

    @Transactional
    public void archivarAnuncio(UUID id) {
        Anuncio anuncio = anuncioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + id));
        anuncio.setArchivado(true);
        anuncioRepository.save(anuncio);
        log.info("Anuncio archivado manualmente: {}", id);
    }

    @Transactional
    public void desarchivarAnuncio(UUID id) {
        Anuncio anuncio = anuncioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + id));
        anuncio.setArchivado(false);
        anuncioRepository.save(anuncio);
        log.info("Anuncio desarchivado manualmente: {}", id);
    }

    @Transactional
    public AnuncioResponse actualizarAnuncio(UUID id, AnuncioRequest request) {
        Anuncio anuncio = anuncioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Anuncio no encontrado: " + id));
        
        anuncio.setTitulo(request.titulo());
        anuncio.setContenido(request.contenido());
        anuncio.setFechaPublicacion(request.fechaPublicacion());
        anuncio.setFechaExpiracion(request.fechaExpiracion());
        anuncio.setUrgente(request.urgente());
        anuncio.setAudiencia(request.audiencia());
        
        Anuncio guardado = anuncioRepository.save(anuncio);
        log.info("Anuncio actualizado: {}", id);
        return toResponse(guardado, false, lecturaRepository.countLecturasByAnuncio(id));
    }

    @Transactional
    public void eliminarAnuncio(UUID id) {
        if (!anuncioRepository.existsById(id)) {
            throw new ResourceNotFoundException("Anuncio no encontrado: " + id);
        }
        // Opcional: Eliminar lecturas asociadas si no hay cascada
        lecturaRepository.deleteByIdAnuncio(id);
        anuncioRepository.deleteById(id);
        log.info("Anuncio eliminado permanentemente: {}", id);
    }

    @Scheduled(cron = "0 0 * * * *") // Cada hora
    @Transactional
    public void archivarAnunciosExpirados() {
        int archivados = anuncioRepository.archiveExpiredAnnouncements(LocalDateTime.now());
        if (archivados > 0) {
            log.info("Se archivaron {} anuncios automáticamente por expiración.", archivados);
        }
    }

    private void enviarNotificacionUrgente(Anuncio anuncio) {
        // Mock de envío de notificación
        log.info("DISPARANDO NOTIFICACIÓN URGENTE: [{}] {}", anuncio.getAudiencia(), anuncio.getTitulo());
    }

    private AnuncioResponse toResponse(Anuncio a, boolean leido, long totalLecturas) {
        return new AnuncioResponse(
                a.getId(),
                a.getTitulo(),
                a.getContenido(),
                a.getFechaPublicacion(),
                a.getFechaExpiracion(),
                Boolean.TRUE.equals(a.getUrgente()),
                a.getAudiencia() != null ? a.getAudiencia() : Audiencia.TODOS,
                Boolean.TRUE.equals(a.getArchivado()),
                leido,
                totalLecturas
        );
    }
}
