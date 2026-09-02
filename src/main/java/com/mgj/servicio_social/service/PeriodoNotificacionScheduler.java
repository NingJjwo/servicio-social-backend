package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.ConfiguracionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.UserNameFormatter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Enviar recordatorio a estudiantes con horas incompletas cuando falten 10 días para el cierre del periodo.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PeriodoNotificacionScheduler {

    private static final String CLAVE_FECHA_CIERRE = "FECHA_CIERRE_PERIODO";
    private static final String CLAVE_META_HORAS    = "META_HORAS_SS";
    private static final double META_HORAS_DEFAULT  = 80.0;

    private final UsuarioRepository usuarioRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final EmailService emailService;

    /**
     * Se ejecuta diariamente a las 7:00 AM, es una tarea programada. 
     */
    @Scheduled(cron = "0 0 7 * * *")
    public void verificarCierrePeriodoYNotificar() {
        log.info(" Iniciando verificación de fecha límite de periodo académico...");

        LocalDate fechaCierre = obtenerFechaCierre();
        if (fechaCierre == null) {
            log.info(" No hay fecha de cierre de periodo configurada. Se omite revisión.");
            return;
        }

        LocalDate hoy = LocalDate.now();
        long diasRestantes = ChronoUnit.DAYS.between(hoy, fechaCierre);

        if (diasRestantes != 10) {
            log.info(" Faltan {} días para el cierre (Se notifica a los 10 días exactamente). Omitiendo.", diasRestantes);
            return;
        }

        double metaHoras = obtenerMetaHoras();
        String fechaFormateada = fechaCierre.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        List<Usuario> estudiantesActivos = usuarioRepository.findByActivo(true);

        log.info("Quedan 10 días para el cierre ({}) - Auditando {} estudiantes...", fechaFormateada, estudiantesActivos.size());

        int notificados = 0;
        for (Usuario est : estudiantesActivos) {
            if (est.getCorreo() == null || est.getCorreo().isBlank()) continue;

            BigDecimal horasSum = actividadEstudianteRepository.sumHorasValidadasByEstudianteId(est.getId());
            double horasValidadas = horasSum != null ? horasSum.doubleValue() : 0.0;

            if (horasValidadas < metaHoras) {
                emailService.enviarRecordatorioCierrePeriodo(
                        est.getCorreo(),
                        UserNameFormatter.format(est),
                        horasValidadas,
                        metaHoras,
                        (int) diasRestantes,
                        fechaFormateada
                );
                notificados++;
            }
        }

        log.info("Verificación completada. Notificaciones enviadas a {} estudiante(s) con horas incompletas.", notificados);
    }

    private LocalDate obtenerFechaCierre() {
        return configuracionRepository.findByClave(CLAVE_FECHA_CIERRE)
                .map(c -> {
                    try {
                        return LocalDate.parse(c.getValor(), DateTimeFormatter.ofPattern("yyyy-MM-dd"));
                    } catch (Exception e) {
                        log.warn(" Formato de fecha inválido en {}: '{}'. Usar YYYY-MM-DD", CLAVE_FECHA_CIERRE, c.getValor());
                        return null;
                    }
                })
                .orElse(null);
    }

    private double obtenerMetaHoras() {
        return configuracionRepository.findByClave(CLAVE_META_HORAS)
                .map(c -> {
                    try {
                        return Double.parseDouble(c.getValor());
                    } catch (Exception e) {
                        return META_HORAS_DEFAULT;
                    }
                })
                .orElse(META_HORAS_DEFAULT);
    }
}
