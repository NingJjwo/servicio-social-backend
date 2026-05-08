package com.mgj.servicio_social.event;

import java.util.UUID;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class AsistenciaInjustificadaEvent extends ApplicationEvent {
    private final UUID idEstudiante;
    private final UUID idActividad;

    public AsistenciaInjustificadaEvent(Object source, UUID idEstudiante, UUID idActividad) {
        super(source);
        this.idEstudiante = idEstudiante;
        this.idActividad = idActividad;
    }
}
