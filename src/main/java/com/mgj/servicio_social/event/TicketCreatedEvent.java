package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.Ticket;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class TicketCreatedEvent extends ApplicationEvent {

    private final Ticket ticket;
    private final String action;

    public TicketCreatedEvent(Object source, Ticket ticket, String action) {
        super(source);
        this.ticket = ticket;
        this.action = action;
    }
}
