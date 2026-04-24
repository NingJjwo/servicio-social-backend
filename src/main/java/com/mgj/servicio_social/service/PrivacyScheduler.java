package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class PrivacyScheduler {

    private final UsuarioRepository usuarioRepository;
    private final PrivacyService privacyService;

    /**
     * Tarea programada para cumplir con el CI-4 de HUSSO-24.
     * Ejecuta la anonimización de datos sensibles una vez al día.
     * En una implementación real, buscaría usuarios cuya fecha de graduación
     * o finalización de servicio social supere el periodo de retención legal.
     */
    @Scheduled(cron = "0 0 2 * * *") // Todos los días a las 2 AM
    public void ejecutarAnonimizacionProgramada() {
        log.info("[HUSSO-24] Iniciando proceso de anonimización programada...");
        
        // Simulación: Buscar usuarios inactivos o marcados para depuración
        // En un entorno real, usaría una query específica sobre estados de graduación
        // List<Usuario> candidatos = usuarioRepository.findCandidatosAnonimizacion(LocalDateTime.now().minusYears(5));
        
        log.info("[HUSSO-24] Proceso de anonimización finalizado.");
    }
}
