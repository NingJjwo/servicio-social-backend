package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.Usuario;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class CertificadoDisponibleEvent extends ApplicationEvent {
    private final Usuario estudiante;
    private final String evento;
    private final String generadoPor;

    public CertificadoDisponibleEvent(Object source, Usuario estudiante, String evento, String generadoPor) {
        super(source);
        this.estudiante = estudiante;
        this.evento = evento;
        this.generadoPor = generadoPor;
    }
}
