package com.mgj.servicio_social.repository;

import com.mgj.servicio_social.model.Ticket;
import com.mgj.servicio_social.model.enums.TicketState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, UUID> {

    boolean existsByTrackingNumber(String trackingNumber);

    Optional<Ticket> findByTrackingNumberIgnoreCase(String trackingNumber);

    List<Ticket> findByReporter_IdOrderByCreatedAtDesc(UUID reporterId);

    List<Ticket> findByAssignee_IdOrderByCreatedAtDesc(UUID assigneeId);

    List<Ticket> findByStateOrderByCreatedAtDesc(TicketState state);

    List<Ticket> findByStateAndCloseDeadlineBefore(TicketState state, LocalDateTime deadline);
}

