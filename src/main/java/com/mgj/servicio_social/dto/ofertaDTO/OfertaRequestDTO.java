package com.mgj.servicio_social.dto.ofertaDTO;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.UUID;

public record OfertaRequestDTO(
    @NotBlank(message = "El nombre de la oferta es obligatorio")
    String nombre,

    @NotBlank(message = "La descripción es obligatoria")
    String descripcion,

    @NotNull(message = "La fecha de inicio es obligatoria")
    LocalDateTime fechaInicio,

    @NotNull(message = "La fecha de fin es obligatoria")
    LocalDateTime fechaFin,

    @NotNull(message = "El número de cupos es obligatorio")
    @DecimalMin(value = "1", message = "Debe haber al menos 1 cupo")
    Integer cupos,

    @NotBlank(message = "El horario es obligatorio")
    String horario,

    @NotBlank(message = "Los requisitos son obligatorios")
    String requisitos,

    @NotBlank(message = "El estado es obligatorio")
    String estado,

    @NotNull(message = "La entidad de servicio social es obligatoria")
    UUID idEntidadSs
) {}
