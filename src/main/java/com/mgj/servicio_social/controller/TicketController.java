package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ticket.CreateTicketRequest;
import com.mgj.servicio_social.dto.ticket.RespondTicketRequest;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping
    public ResponseEntity<ModeloGenerico> create(@Valid @RequestBody CreateTicketRequest request,
                                                 JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.create(request, token));
    }

    @GetMapping("/mios")
    public ResponseEntity<ModeloGenerico> listMyTickets(JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.listByReporter(token));
    }

    @GetMapping
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> listAll() {
        return ResponseEntity.ok(ticketService.listAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ModeloGenerico> getById(@PathVariable UUID id, JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.getById(id, token));
    }

    @GetMapping("/numero/{numero}")
    public ResponseEntity<ModeloGenerico> getByTrackingNumber(@PathVariable String numero,
                                                              JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.getByTrackingNumber(numero, token));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> respond(@PathVariable UUID id,
                                                  @RequestBody RespondTicketRequest request,
                                                  JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.respond(id, request, token));
    }
}
