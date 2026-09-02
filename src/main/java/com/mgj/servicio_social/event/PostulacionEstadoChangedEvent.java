package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.PostulacionEstudiante;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class PostulacionEstadoChangedEvent extends ApplicationEvent {
    private final PostulacionEstudiante postulacion;
    private final boolean aceptada;

    public PostulacionEstadoChangedEvent(Object source, PostulacionEstudiante postulacion, boolean aceptada) {
        super(source);
        this.postulacion = postulacion;
        this.aceptada = aceptada;
    }
}
