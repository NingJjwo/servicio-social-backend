package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.TicketInteraction;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface TicketInteractionRepository extends JpaRepository<TicketInteraction, UUID> {

    @EntityGraph(attributePaths = {"author"})
    List<TicketInteraction> findByTicket_IdOrderByCreatedAtAsc(UUID ticketId);

    @EntityGraph(attributePaths = {"author"})
    List<TicketInteraction> findByTicket_IdInOrderByCreatedAtAsc(Set<UUID> ticketIds);
}
