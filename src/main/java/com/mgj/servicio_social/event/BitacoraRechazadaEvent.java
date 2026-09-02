package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.ActividadEstudiante;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class BitacoraRechazadaEvent extends ApplicationEvent {
    private final ActividadEstudiante actividadEstudiante;
    private final String motivoRechazo;

    public BitacoraRechazadaEvent(Object source, ActividadEstudiante actividadEstudiante, String motivoRechazo) {
        super(source);
        this.actividadEstudiante = actividadEstudiante;
        this.motivoRechazo = motivoRechazo;
    }
}
