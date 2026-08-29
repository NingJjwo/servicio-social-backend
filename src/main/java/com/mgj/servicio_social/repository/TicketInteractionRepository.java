package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.TicketInteraction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface TicketInteractionRepository extends JpaRepository<TicketInteraction, UUID> {

    List<TicketInteraction> findByTicket_IdOrderByCreatedAtAsc(UUID ticketId);
}
