package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.ticket.CreateTicketRequest;
import com.mgj.servicio_social.dto.ticket.RespondTicketRequest;
import com.mgj.servicio_social.dto.ticket.TicketResponse;
import com.mgj.servicio_social.event.TicketCreatedEvent;
import com.mgj.servicio_social.event.TicketUpdatedEvent;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.GenericData;
import com.mgj.servicio_social.model.GenericListData;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.Ticket;
import com.mgj.servicio_social.model.TicketInteraction;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.enums.TicketInteractionType;
import com.mgj.servicio_social.model.enums.TicketPriority;
import com.mgj.servicio_social.model.enums.TicketSatisfaction;
import com.mgj.servicio_social.model.enums.TicketState;
import com.mgj.servicio_social.repository.TicketInteractionRepository;
import com.mgj.servicio_social.repository.TicketRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.util.TokenPrincipalExtractor;
import com.mgj.servicio_social.util.TrackingNumberGenerator;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;
    private final TicketInteractionRepository interactionRepository;
    private final UsuarioRepository usuarioRepository;

    private final ApplicationEventPublisher eventPublisher;
    private final TrackingNumberGenerator trackingNumberGenerator;
    private final TicketStateMachine stateMachine;
    private final TicketMapper ticketMapper;
    private final TokenPrincipalExtractor tokenExtractor;

    @Transactional
    public ModeloGenerico create(CreateTicketRequest request, JwtAuthenticationToken token) {
        Usuario reporter = resolveUser(tokenExtractor.extractUserId(token));
        TicketPriority priority = parsePriority(request.priority());

        Ticket ticket = ticketRepository.save(buildTicket(reporter, request, priority));

        stateMachine.addInteraction(ticket, reporter,
                "Ticket creado con prioridad " + priority + ". Tiempo estimado de respuesta: "
                        + priority.estimatedResponseTime() + ".",
                TicketInteractionType.COMENTARIO, true);

        escalarSiPrioridadAlta(ticket, reporter, priority);

        eventPublisher.publishEvent(new TicketCreatedEvent(this, ticket, "CREATE"));
        return GenericData.<TicketResponse>builder().data(ticketMapper.toResponse(ticket)).build();
    }

    @Transactional
    public ModeloGenerico respond(UUID ticketId, RespondTicketRequest request, JwtAuthenticationToken token) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));

        if (ticket.estaCerrado()) {
            throw new BadRequestException("El ticket está cerrado y no admite más cambios");
        }

        Usuario author = resolveUser(tokenExtractor.extractUserId(token));
        String previousState = ticket.getState().name();

        applyMessage(ticket, author, request);
        applyStateChange(ticket, author, request, previousState);
        applyAssignee(ticket, request);
        applySatisfaction(ticket, author, request);

        ticket.setUpdatedAt(LocalDateTime.now());
        ticket = ticketRepository.save(ticket);

        eventPublisher.publishEvent(new TicketUpdatedEvent(this, ticket, request.message(), previousState));
        return GenericData.<TicketResponse>builder().data(ticketMapper.toResponse(ticket)).build();
    }

    @Transactional(readOnly = true)
    public ModeloGenerico listByReporter(JwtAuthenticationToken token) {
        List<Ticket> tickets = ticketRepository
                .findByReporter_IdOrderByCreatedAtDesc(tokenExtractor.extractUserId(token));
        return GenericListData.<TicketResponse>builder().data(mapTickets(tickets)).build();
    }

    @Transactional(readOnly = true)
    public ModeloGenerico listAll() {
        List<Ticket> tickets = ticketRepository.findAll();
        return GenericListData.<TicketResponse>builder().data(mapTickets(tickets)).build();
    }

    @Transactional(readOnly = true)
    public ModeloGenerico getById(UUID ticketId, JwtAuthenticationToken token) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));

        authorizeRead(ticket, token);

        TicketResponse response = ticketMapper.toResponse(ticket);
        return GenericData.<TicketResponse>builder().data(response).build();
    }

    @Transactional(readOnly = true)
    public ModeloGenerico getByTrackingNumber(String trackingNumber, JwtAuthenticationToken token) {
        Ticket ticket = ticketRepository.findByTrackingNumberIgnoreCase(trackingNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket no encontrado"));

        authorizeRead(ticket, token);

        TicketResponse response = ticketMapper.toResponse(ticket);
        return GenericData.<TicketResponse>builder().data(response).build();
    }

    private List<TicketResponse> mapTickets(List<Ticket> tickets) {
        Set<UUID> ticketIds = tickets.stream().map(Ticket::getId).collect(Collectors.toSet());
        Map<UUID, List<TicketInteraction>> interactionsByTicket = interactionRepository
                .findByTicket_IdInOrderByCreatedAtAsc(ticketIds).stream()
                .collect(Collectors.groupingBy(i -> i.getTicket().getId()));
        return tickets.stream()
                .map(t -> ticketMapper.toResponse(t, interactionsByTicket.getOrDefault(t.getId(), List.of())))
                .toList();
    }

    private void authorizeRead(Ticket ticket, JwtAuthenticationToken token) {
        if (tokenExtractor.isAdmin(token)) return;
        if (!ticket.getReporter().getId().equals(tokenExtractor.extractUserId(token))) {
            throw new ResourceNotFoundException("Ticket no encontrado");
        }
    }

    private void applyMessage(Ticket ticket, Usuario author, RespondTicketRequest request) {
        if (request.message() == null || request.message().isBlank()) return;
        stateMachine.addInteraction(ticket, author, request.message(),
                TicketInteractionType.COMENTARIO, false);
    }

    private void applyStateChange(Ticket ticket, Usuario author, RespondTicketRequest request,
                                   String previousState) {
        if (request.state() == null || request.state().isBlank()) return;
        TicketState newState = parseState(request.state());
        if (ticket.estaEnEstado(newState)) return;
        stateMachine.transition(ticket, author, newState, previousState);
    }

    private void applyAssignee(Ticket ticket, RespondTicketRequest request) {
        if (request.assigneeId() == null) return;
        Usuario assignee = usuarioRepository.findById(request.assigneeId())
                .orElseThrow(() -> new ResourceNotFoundException("Técnico no encontrado"));
        ticket.setAssignee(assignee);
    }

    private void applySatisfaction(Ticket ticket, Usuario author, RespondTicketRequest request) {
        if (request.satisfaction() == null || request.satisfaction().isBlank()) return;
        if (!ticket.getReporter().getId().equals(author.getId())) {
            throw new BadRequestException("Solo el reportante puede confirmar la satisfacción");
        }
        TicketSatisfaction satisfaction = parseSatisfaction(request.satisfaction());
        ticket.setSatisfaction(satisfaction);
        if (satisfaction != TicketSatisfaction.SATISFECHO) return;
        stateMachine.close(ticket, author);
    }

    private void escalarSiPrioridadAlta(Ticket ticket, Usuario reporter, TicketPriority priority) {
        if (priority != TicketPriority.ALTA) {
            return;
        }
        stateMachine.transition(ticket, reporter, TicketState.ESCALADO, TicketState.ABIERTO.name());
    }

    private Ticket buildTicket(Usuario reporter, CreateTicketRequest request, TicketPriority priority) {
        return Ticket.builder()
                .trackingNumber(trackingNumberGenerator.generate())
                .problemType(request.problemType())
                .description(request.description())
                .evidence(request.evidence())
                .priority(priority)
                .state(TicketState.ABIERTO)
                .reporter(reporter)
                .estimatedResponseTime(priority.estimatedResponseTime())
                .createdAt(LocalDateTime.now())
                .build();
    }

    private Usuario resolveUser(UUID userId) {
        return usuarioRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));
    }

    private TicketPriority parsePriority(String value) {
        return parseEnum(TicketPriority.class, value, "prioridad");
    }

    private TicketState parseState(String value) {
        return parseEnum(TicketState.class, value, "estado");
    }

    private TicketSatisfaction parseSatisfaction(String value) {
        return parseEnum(TicketSatisfaction.class, value, "satisfacción");
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String value, String label) {
        try {
            return Enum.valueOf(enumType, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Valor inválido para " + label + ": " + value);
        }
    }
}
