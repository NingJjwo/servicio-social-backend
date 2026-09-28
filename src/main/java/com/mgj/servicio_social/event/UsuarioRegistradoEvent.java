package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.Usuario;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class UsuarioRegistradoEvent extends ApplicationEvent {
    private final Usuario usuario;
    private final String clave;

    public UsuarioRegistradoEvent(Object source, Usuario usuario, String clave) {
        super(source);
        this.usuario = usuario;
        this.clave = clave;
    }
}
