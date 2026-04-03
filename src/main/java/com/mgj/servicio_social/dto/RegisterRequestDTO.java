package com.mgj.servicio_social.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

public record RegisterRequestDTO(
    @NotBlank(message = "El número de identificación es obligatorio")
    String identificacion,

    @NotNull(message = "El tipo de identificación es obligatorio")
    UUID idTipoIdentificacion,

    @NotBlank(message = "Los nombres son obligatorios")
    String nombres,

    @NotBlank(message = "Los apellidos son obligatorios")
    String apellidos,

    @NotBlank(message = "El teléfono es obligatorio")
    String telefono,

    @NotBlank(message = "La dirección es obligatoria")
    String direccion,

    @Email(message = "El correo no tiene un formato válido")
    @NotBlank(message = "El correo es obligatorio")
    String correo,

    @NotBlank(message = "La contraseña es obligatoria")
    String clave,

    @NotNull(message = "El rol es obligatorio")
    BigDecimal rol,

    @NotNull(message = "La entidad educativa es obligatoria")
    UUID idEntidadEducativa,

    @NotNull(message = "La entidad de servicio social es obligatoria")
    UUID idEntidadSs
) {}
