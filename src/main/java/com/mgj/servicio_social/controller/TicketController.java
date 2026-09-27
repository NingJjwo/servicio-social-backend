package com.mgj.servicio_social.controller;

import com.mgj.servicio_social.dto.ticket.CreateTicketRequest;
import com.mgj.servicio_social.dto.ticket.RespondTicketRequest;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.service.TicketService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
@Tag(name = "Tickets de Soporte", description = "Gestión de los tickets de soporte técnico y administrativo reportados por los usuarios")
public class TicketController {

    private final TicketService ticketService;

    @Operation(summary = "Crear un ticket de soporte", description = "Registra un nuevo ticket de soporte con el tipo de problema, la descripción y la prioridad del reporte.")
    @PostMapping
    public ResponseEntity<ModeloGenerico> create(@Valid @RequestBody CreateTicketRequest request,
                                                 JwtAuthenticationToken token) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ticketService.create(request, token));
    }

    @Operation(summary = "Listar mis tickets", description = "Devuelve los tickets de soporte creados por el usuario autenticado actualmente.")
    @GetMapping("/mios")
    public ResponseEntity<ModeloGenerico> listMyTickets(JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.listByReporter(token));
    }

    @Operation(summary = "Listar todos los tickets", description = "Devuelve el listado completo de tickets de soporte registrados en el sistema (solo administradores).")
    @GetMapping
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> listAll() {
        return ResponseEntity.ok(ticketService.listAll());
    }

    @Operation(summary = "Ver detalle de un ticket", description = "Consulta la información completa de un ticket de soporte a partir de su identificador único (UUID).")
    @GetMapping("/{id}")
    public ResponseEntity<ModeloGenerico> getById(@PathVariable UUID id, JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.getById(id, token));
    }

    @Operation(summary = "Buscar ticket por número de seguimiento", description = "Obtiene un ticket de soporte usando su número de seguimiento único.")
    @GetMapping("/numero/{numero}")
    public ResponseEntity<ModeloGenerico> getByTrackingNumber(@PathVariable String numero,
                                                              JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.getByTrackingNumber(numero, token));
    }

    @Operation(summary = "Responder o actualizar ticket", description = "Registra una respuesta, cambia el estado, asigna responsable o valora la satisfacción de un ticket de soporte (solo administradores).")
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('Admin')")
    public ResponseEntity<ModeloGenerico> respond(@PathVariable UUID id,
                                                  @RequestBody RespondTicketRequest request,
                                                  JwtAuthenticationToken token) {
        return ResponseEntity.ok(ticketService.respond(id, request, token));
    }
}