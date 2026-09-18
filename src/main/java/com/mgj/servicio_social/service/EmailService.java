package com.mgj.servicio_social.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;

    @Value("${spring.mail.from}")
    private String fromEmail;

    @Value("${app.privacy.dpo-email}")
    private String dpoEmail;

    public void enviarCodigoRecuperacion(String destinatario, String codigo) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom("mapabon222@umariana.edu.co");
            message.setTo(destinatario);
            message.setSubject("Código de Recuperación - Servicio Social");
            message.setText("Hola,\n\nHas solicitado restablecer tu contraseña. Tu código de verificación es:\n\n"
                            + codigo + "\n\nEste código es válido por 15 minutos.\n\nSi no solicitaste esto, ignora este correo.");

            mailSender.send(message);
            log.info("Correo de recuperación enviado a: {}", destinatario);
        } catch (Exception e) {
            log.error("Error al enviar correo a {}: {}", destinatario, e.getMessage());
            throw new RuntimeException("No se pudo enviar el correo de recuperación.", e);
        }
    }

    @Async
    public void sendEmail(String to, String subject, String templateName, Map<String, Object> variables) {
        try {
            MimeMessage mimeMessage = buildMessage(to, subject, templateName, variables);
            mailSender.send(mimeMessage);
            log.info("Correo enviado exitosamente a {}", to);

        } catch (MessagingException e) {
            log.error("Error al enviar correo a {}: {}", to, e.getMessage());
        }
    }

    public void sendStudentCredentials(String to, String nombres, String password) {
        Map<String, Object> variables = Map.of(
                "nombres", nombres,
                "email", to,
                "password", password
        );
        sendEmail(to, "Bienvenido al Sistema de Servicio Social", "student-registration", variables);
    }

    @Async
    public void enviarNotificacionDPO(String usuarioCorreo, String accion, String detalle) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(dpoEmail);
            message.setSubject("Solicitud de Datos Personales (Ley 1581) - " + accion);
            message.setText("Se ha registrado una solicitud de derechos ARCO.\n\n" +
                            "Usuario: " + usuarioCorreo + "\n" +
                            "Acción: " + accion + "\n" +
                            "Detalle: " + detalle + "\n\n" +
                            "Por favor, proceda según el protocolo de protección de datos.");

            mailSender.send(message);
            log.info("Notificación DPO enviada para acción {} de usuario {}", accion, usuarioCorreo);
        } catch (Exception e) {
            log.error("Error al enviar notificación DPO: {}", e.getMessage());
        }
    }

    @Async
    public void enviarNotificacionCambioRol(String destinatario, List<String> nuevosRoles) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(destinatario);
            message.setSubject("Actualización de Roles - Servicio Social");
            message.setText("Hola,\n\nTus roles en el sistema han sido actualizados.\n" +
                            "Tus nuevos roles son: " + String.join(", ", nuevosRoles) + "\n\n" +
                            "Si consideras que esto es un error, por favor contacta al administrador.");
            mailSender.send(message);
        } catch (Exception e) {
            log.error("Error al enviar notificación de cambio de rol a {}: {}", destinatario, e.getMessage());
        }
    }

    @Async
    public void enviarNotificacionPostulacion(String destinatario, String nombreEstudiante, String tituloPlaza,
                                               String nombreEntidad, boolean esAceptada) {
        if (destinatario == null || destinatario.isBlank()) return;
        String estadoStr = esAceptada ? "ACEPTADA" : "RECHAZADA";
        Map<String, Object> variables = Map.of(
                "nombreEstudiante", orDefault(nombreEstudiante, "Estudiante"),
                "tituloPlaza", orDefault(tituloPlaza, "Plaza de Servicio Social"),
                "nombreEntidad", orDefault(nombreEntidad, "Entidad de Servicio Social"),
                "esAceptada", esAceptada
        );
        sendEmail(destinatario, "Actualización de Postulación (" + estadoStr + ") - Servicio Social",
                "postulacion-estado", variables);
    }

    @Async
    public void enviarNotificacionBitacoraRechazada(String destinatario, String nombreEstudiante,
                                                     String tituloActividad, Object horas, String motivoRechazo) {
        if (destinatario == null || destinatario.isBlank()) return;
        Map<String, Object> variables = Map.of(
                "nombreEstudiante", orDefault(nombreEstudiante, "Estudiante"),
                "tituloActividad", orDefault(tituloActividad, "Actividad / Bitácora"),
                "horas", horas != null ? horas : 0,
                "motivoRechazo", orDefaultIfBlank(motivoRechazo, "No especificado")
        );
        sendEmail(destinatario, "Observación / Rechazo en Bitácora - Servicio Social",
                "bitacora-rechazada", variables);
    }

    @Async
    public void enviarRecordatorioCierrePeriodo(String destinatario, String nombreEstudiante,
                                                double horasCompletadas, double horasMeta,
                                                int diasRestantes, String fechaCierre) {
        if (destinatario == null || destinatario.isBlank()) return;
        double porcentaje = horasMeta > 0 ? Math.min(100.0, Math.round((horasCompletadas / horasMeta * 100.0) * 10.0) / 10.0) : 0;
        Map<String, Object> variables = Map.of(
                "nombreEstudiante", orDefault(nombreEstudiante, "Estudiante"),
                "horasCompletadas", (int) horasCompletadas,
                "horasMeta", (int) horasMeta,
                "diasRestantes", diasRestantes,
                "porcentaje", porcentaje,
                "fechaCierre", orDefault(fechaCierre, "Próximamente")
        );
        sendEmail(destinatario, "⚠️ Recordatorio: " + diasRestantes + " días para el Cierre de Periodo - Servicio Social",
                "periodo-recordatorio", variables);
    }

    @Async
    public void enviarNotificacionNuevaPlaza(String destinatario, String nombreEstudiante,
                                             String tituloPlaza, String nombreEntidad,
                                             String municipio, Integer cupos, String descripcion) {
        if (destinatario == null || destinatario.isBlank()) return;
        Map<String, Object> variables = Map.of(
                "nombreEstudiante", orDefault(nombreEstudiante, "Estudiante"),
                "tituloPlaza", orDefault(tituloPlaza, "Nueva Plaza"),
                "nombreEntidad", orDefault(nombreEntidad, "Entidad de Servicio Social"),
                "municipio", orDefault(municipio, "N/A"),
                "cupos", cupos != null ? cupos : 0,
                "descripcion", orDefault(descripcion, "Sin descripción detallada")
        );
        sendEmail(destinatario, "📢 Nueva Plaza Disponible: " + tituloPlaza,
                "nueva-plaza", variables);
    }

    @Async
    public void enviarNotificacionCertificado(String destinatario, String nombreDestinatario,
                                              String nombreEstudiante, String evento,
                                              String generadoPor, String fecha) {
        if (destinatario == null || destinatario.isBlank()) return;
        Map<String, Object> variables = Map.of(
                "nombre", orDefault(nombreDestinatario, "Usuario"),
                "nombreEstudiante", orDefault(nombreEstudiante, "Estudiante"),
                "evento", orDefault(evento, "CERTIFICADO DISPONIBLE"),
                "generadoPor", orDefault(generadoPor, "Sistema ServiSocial"),
                "fecha", orDefault(fecha, "Reciente")
        );
        sendEmail(destinatario, "🎓 Certificado de Servicio Social Disponible - " + nombreEstudiante,
                "certificado-disponible", variables);
    }

    private String orDefault(String value, String defaultValue) {
        return value != null ? value : defaultValue;
    }

    private String orDefaultIfBlank(String value, String defaultValue) {
        return value != null && !value.isBlank() ? value : defaultValue;
    }

    private MimeMessage buildMessage(String to, String subject, String templateName, Map<String, Object> variables)
            throws MessagingException {
        MimeMessage mimeMessage = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                mimeMessage,
                MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
                StandardCharsets.UTF_8.name()
        );

        Context context = new Context();
        context.setVariables(variables);
        String htmlContent = templateEngine.process("emails/" + templateName, context);

        helper.setTo(to);
        helper.setSubject(subject);
        helper.setFrom(fromEmail);
        helper.setText(htmlContent, true);

        return mimeMessage;
    }
}