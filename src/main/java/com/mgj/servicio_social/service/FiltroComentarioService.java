package com.mgj.servicio_social.service;

import com.mgj.servicio_social.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Slf4j
@Service
public class FiltroComentarioService {

    private static final List<String> PALABRAS_PROHIBIDAS = List.of(
            "mierda", "puta", "puto", "idiota", "imbecil", "imbécil",
            "estupido", "estúpido", "estupida", "estúpida",
            "pendejo", "pendeja", "hijueputa", "malparido", "malparida",
            "culero", "culera", "cabrón", "cabron", "zorra", "marica",
            "maricón", "maricon", "hdp", "hp",
            "negro de mierda", "india", "indio",
            "asco", "basura", "inútil", "inutil"
    );

    public void validar(String comentario) {
        if (comentario == null || comentario.isBlank()) {
            return; // comentario vacío es válido
        }

        String normalizado = comentario.toLowerCase(Locale.ROOT);

        PALABRAS_PROHIBIDAS.stream()
                .filter(normalizado::contains)
                .findFirst()
                .ifPresent(palabra -> {
                    log.warn("[Comentarios] Comentario rechazado por contenido ofensivo. Palabra detectada: '{}'", palabra);
                    throw new BadRequestException(
                            "El comentario contiene palabras inapropiadas. Por favor revise el contenido antes de enviar.");
                });
    }
}
