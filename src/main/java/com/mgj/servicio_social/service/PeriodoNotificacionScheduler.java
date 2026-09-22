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
import java.util.function.Function;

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

    @Scheduled(cron = "0 0 7 * * *")
    public void verificarCierrePeriodoYNotificar() {
        log.info(" Iniciando verificación de fecha límite de periodo académico...");

        LocalDate fechaCierre = obtenerFechaCierre();
        if (fechaCierre == null) {
            log.info(" No hay fecha de cierre de periodo configurada. Se omite revisión.");
            return;
        }

        long diasRestantes = ChronoUnit.DAYS.between(LocalDate.now(), fechaCierre);
        if (diasRestantes != 10) {
            log.info(" Faltan {} días para el cierre (Se notifica a los 10 días exactamente). Omitiendo.", diasRestantes);
            return;
        }

        notificarEstudiantesConHorasIncompletas(fechaCierre, diasRestantes);
    }

    private void notificarEstudiantesConHorasIncompletas(LocalDate fechaCierre, long diasRestantes) {
        double metaHoras = obtenerMetaHoras();
        String fechaFormateada = fechaCierre.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        List<Usuario> estudiantesActivos = usuarioRepository.findByActivo(true);

        log.info("Quedan 10 días para el cierre ({}) - Auditando {} estudiantes...", fechaFormateada, estudiantesActivos.size());

        int notificados = 0;
        for (Usuario est : estudiantesActivos) {
            if (est.getCorreo() == null || est.getCorreo().isBlank()) continue;

            double horasValidadas = horasValidadasDe(est);
            if (horasValidadas < metaHoras) {
                enviarRecordatorio(est, horasValidadas, metaHoras, diasRestantes, fechaFormateada);
                notificados++;
            }
        }

        log.info("Verificación completada. Notificaciones enviadas a {} estudiante(s) con horas incompletas.", notificados);
    }

    private double horasValidadasDe(Usuario est) {
        BigDecimal horasSum = actividadEstudianteRepository.sumHorasValidadasByEstudianteId(est.getId());
        return horasSum != null ? horasSum.doubleValue() : 0.0;
    }

    private void enviarRecordatorio(Usuario est, double horasValidadas, double metaHoras, long diasRestantes, String fechaFormateada) {
        emailService.enviarRecordatorioCierrePeriodo(
                est.getCorreo(),
                UserNameFormatter.format(est),
                horasValidadas,
                metaHoras,
                (int) diasRestantes,
                fechaFormateada
        );
    }

    private LocalDate obtenerFechaCierre() {
        return parseConfig(CLAVE_FECHA_CIERRE,
                v -> LocalDate.parse(v, DateTimeFormatter.ofPattern("yyyy-MM-dd")),
                null);
    }

    private double obtenerMetaHoras() {
        return parseConfig(CLAVE_META_HORAS, Double::parseDouble, META_HORAS_DEFAULT);
    }

    private <T> T parseConfig(String clave, Function<String, T> parser, T defaultValue) {
        return configuracionRepository.findByClave(clave)
                .map(c -> {
                    try {
                        return parser.apply(c.getValor());
                    } catch (Exception e) {
                        log.warn("Valor inválido en {}: '{}'", clave, c.getValor());
                        return defaultValue;
                    }
                })
                .orElse(defaultValue);
    }
}