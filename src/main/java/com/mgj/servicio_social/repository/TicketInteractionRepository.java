package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.TicketInteraction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface TicketInteractionRepository extends JpaRepository<TicketInteraction, UUID> {

    List<TicketInteraction> findByTicket_IdOrderByCreatedAtAsc(UUID ticketId);
}
