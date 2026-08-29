package com.mgj.servicio_social.event;

import com.mgj.servicio_social.model.Ticket;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class TicketUpdatedEvent extends ApplicationEvent {

    private final Ticket ticket;
    private final String message;
    private final String previousState;

    public TicketUpdatedEvent(Object source, Ticket ticket, String message, String previousState) {
        super(source);
        this.ticket = ticket;
        this.message = message;
        this.previousState = previousState;
    }
}
