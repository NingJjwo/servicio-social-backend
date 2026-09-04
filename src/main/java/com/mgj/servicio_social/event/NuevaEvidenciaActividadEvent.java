package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.ActividadEstudiante;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class NuevaEvidenciaActividadEvent extends ApplicationEvent {
    private final ActividadEstudiante actividadEstudiante;

    public NuevaEvidenciaActividadEvent(Object source, ActividadEstudiante actividadEstudiante) {
        super(source);
        this.actividadEstudiante = actividadEstudiante;
    }
}
