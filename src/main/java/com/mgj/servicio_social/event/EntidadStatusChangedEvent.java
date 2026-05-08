package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.enums.EstadoEntidad;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class EntidadStatusChangedEvent extends ApplicationEvent {
    private final Entidad entidad;
    private final EstadoEntidad estadoAnterior;
    private final String motivo;
    private final String cambiadoPor;

    public EntidadStatusChangedEvent(Object source, Entidad entidad, EstadoEntidad estadoAnterior, String motivo, String cambiadoPor) {
        super(source);
        this.entidad = entidad;
        this.estadoAnterior = estadoAnterior;
        this.motivo = motivo;
        this.cambiadoPor = cambiadoPor;
    }
}
