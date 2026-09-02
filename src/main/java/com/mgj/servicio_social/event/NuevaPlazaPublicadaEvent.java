package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.OfertaEntidad;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class NuevaPlazaPublicadaEvent extends ApplicationEvent {
    private final OfertaEntidad oferta;

    public NuevaPlazaPublicadaEvent(Object source, OfertaEntidad oferta) {
        super(source);
        this.oferta = oferta;
    }
}
