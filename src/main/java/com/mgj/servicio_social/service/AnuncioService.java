package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.anuncio.AnuncioRequest;
import com.mgj.servicio_social.dto.anuncio.AnuncioResponse;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Anuncio;
import com.mgj.servicio_social.model.AnuncioLectura;
import com.mgj.servicio_social.model.enums.Audiencia;
import com.mgj.servicio_social.repository.AnuncioLecturaRepository;
import com.mgj.servicio_social.repository.AnuncioRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnuncioService {

    private final AnuncioRepository anuncioRepository;
    private final AnuncioLecturaRepository lecturaRepository;

    @Transactional(readOnly = true)
    public List<AnuncioResponse> getAnunciosActivos() {
        UUID usuarioId = SecurityUtils.getCurrentUserId();
        Audiencia audiencia = resolveAudiencia();
        LocalDateTime ahora = LocalDateTime.now();
        log.info("[Anuncios] Buscando anuncios activos para audiencia {} y fecha {}", audiencia, ahora);

        List<Anuncio> anuncios = anuncioRepository.findActiveAnnouncements(ahora, audiencia);
        log.info("[Anuncios] Encontrados {} anuncios activos en DB", anuncios.size());

        boolean autenticado = usuarioId != null;
        Set<UUID> anuncioIds = anuncios.stream().map(Anuncio::getId).collect(Collectors.toSet());
        Set<UUID> leidos = autenticado ? lecturaRepository.findIdAnuncioLeidosByUsuario(anuncioIds, usuarioId) : Set.of();
        Map<UUID, Long> totalLecturas = contarLecturas(anuncioIds);

        return anuncios.stream().map(a -> {
            boolean leido = autenticado && leidos.contains(a.getId());
            long total = totalLecturas.getOrDefault(a.getId(), 0L);
            return AnuncioResponse.from(a, leido, total);
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<AnuncioResponse> getAllAnunciosAdmin() {
        log.info("[Anuncios] Buscando todos los anuncios para administración");
        List<Anuncio> anuncios = anuncioRepository.findAllByOrderByFechaCreacionDesc();
        log.info("[Anuncios] Encontrados {} anuncios en DB para admin", anuncios.size());
        Set<UUID> anuncioIds = anuncios.stream().map(Anuncio::getId).collect(Collectors.toSet());
        Map<UUID, Long> totalLecturas = contarLecturas(anuncioIds);
        return anuncios.stream()
                .map(a -> AnuncioResponse.from(a, false, totalLecturas.getOrDefault(a.getId(), 0L)))
                .toList();
    }

    @Transactional
    public AnuncioResponse crearAnuncio(AnuncioRequest request) {
        UUID creadorId = SecurityUtils.getCurrentUserId();
        Anuncio anuncio = construirAnuncio(request, creadorId);

        Anuncio guardado = anuncioRepository.save(anuncio);
        log.info("Nuevo anuncio creado: {} por coordinador {}", guardado.getId(), creadorId);

        notificarSiUrgente(guardado);
        return AnuncioResponse.from(guardado, false, 0);
    }

    @Transactional
    public void marcarComoLeido(UUID anuncioId) {
        if (!anuncioRepository.existsById(anuncioId)) {
            throw new ResourceNotFoundException("Anuncio no encontrado: " + anuncioId);
        }

        UUID usuarioId = SecurityUtils.getCurrentUserId();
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
        return AnuncioResponse.from(guardado, false, lecturaRepository.countLecturasByAnuncio(id));
    }

    @Transactional
    public void eliminarAnuncio(UUID id) {
        if (!anuncioRepository.existsById(id)) {
            throw new ResourceNotFoundException("Anuncio no encontrado: " + id);
        }
        lecturaRepository.deleteByIdAnuncio(id);
        anuncioRepository.deleteById(id);
        log.info("Anuncio eliminado permanentemente: {}", id);
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void archivarAnunciosExpirados() {
        int archivados = anuncioRepository.archiveExpiredAnnouncements(LocalDateTime.now());
        if (archivados > 0) {
            log.info("Se archivaron {} anuncios automáticamente por expiración.", archivados);
        }
    }

    private Map<UUID, Long> contarLecturas(Set<UUID> anuncioIds) {
        if (anuncioIds.isEmpty()) {
            return Map.of();
        }
        return lecturaRepository.countByIdAnuncioIn(anuncioIds).stream()
                .collect(Collectors.toMap(
                        row -> (UUID) row[0],
                        row -> ((Number) row[1]).longValue()));
    }

    private Audiencia resolveAudiencia() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities() == null) {
            return Audiencia.TODOS;
        }
        Set<String> authorities = auth.getAuthorities().stream()
                .map(a -> a.getAuthority().toLowerCase())
                .collect(Collectors.toSet());
        if (authorities.contains("role_entidad")) {
            return Audiencia.ENTIDADES;
        }
        if (authorities.contains("role_estudiante")) {
            return Audiencia.ESTUDIANTES;
        }
        return Audiencia.TODOS;
    }

    private Anuncio construirAnuncio(AnuncioRequest request, UUID creadorId) {
        return Anuncio.builder()
                .titulo(request.titulo())
                .contenido(request.contenido())
                .fechaPublicacion(request.fechaPublicacion() != null ? request.fechaPublicacion() : LocalDateTime.now())
                .fechaExpiracion(request.fechaExpiracion())
                .urgente(request.urgente())
                .audiencia(request.audiencia() != null ? request.audiencia() : Audiencia.TODOS)
                .idCreador(creadorId)
                .build();
    }

    private void notificarSiUrgente(Anuncio anuncio) {
        if (Boolean.TRUE.equals(anuncio.getUrgente())) {
            enviarNotificacionUrgente(anuncio);
        }
    }

    private void enviarNotificacionUrgente(Anuncio anuncio) {
        log.info("DISPARANDO NOTIFICACIÓN URGENTE: [{}] {}", anuncio.getAudiencia(), anuncio.getTitulo());
    }
}
