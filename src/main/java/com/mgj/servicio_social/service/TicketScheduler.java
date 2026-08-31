package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.Ticket;
import com.mgj.servicio_social.model.enums.TicketSatisfaction;
import com.mgj.servicio_social.model.enums.TicketState;
import com.mgj.servicio_social.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class TicketScheduler {

    private final TicketRepository ticketRepository;

    @Scheduled(cron = "0 */15 * * * *")
    @Transactional
    public void closeExpiredTickets() {
        LocalDateTime deadline = LocalDateTime.now().minusHours(48);
        List<Ticket> expired = ticketRepository.findByStateAndCloseDeadlineBefore(TicketState.RESUELTO, deadline);
        for (Ticket ticket : expired) {
            ticket.setState(TicketState.CERRADO);
            ticket.setSatisfaction(TicketSatisfaction.SIN_RESPONDER);
            ticket.setUpdatedAt(LocalDateTime.now());
            ticketRepository.save(ticket);
            log.info("[HUSSO-18] Ticket {} cerrado automaticamente por vencimiento de 48h", ticket.getTrackingNumber());
        }
    }
}
