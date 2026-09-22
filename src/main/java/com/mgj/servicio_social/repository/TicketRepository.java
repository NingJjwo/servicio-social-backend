package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Ticket;
import com.mgj.servicio_social.model.enums.TicketState;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    boolean existsByTrackingNumber(String trackingNumber);

    @EntityGraph(attributePaths = {"reporter", "assignee"})
    Optional<Ticket> findByTrackingNumberIgnoreCase(String trackingNumber);

    @EntityGraph(attributePaths = {"reporter", "assignee"})
    List<Ticket> findByReporter_IdOrderByCreatedAtDesc(UUID reporterId);

    @EntityGraph(attributePaths = {"reporter", "assignee"})
    List<Ticket> findByAssignee_IdOrderByCreatedAtDesc(UUID assigneeId);

    @EntityGraph(attributePaths = {"reporter", "assignee"})
    List<Ticket> findByStateOrderByCreatedAtDesc(TicketState state);

    @Override
    @EntityGraph(attributePaths = {"reporter", "assignee"})
    List<Ticket> findAll();

    List<Ticket> findByStateAndCloseDeadlineBefore(TicketState state, LocalDateTime deadline);
}

