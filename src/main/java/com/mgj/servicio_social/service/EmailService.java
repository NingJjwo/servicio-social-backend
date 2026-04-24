package com.mgj.servicio_social.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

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
            throw new RuntimeException("No se pudo enviar el correo de recuperación.");
        }
    }
}
