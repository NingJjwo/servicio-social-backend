package com.mgj.servicio_social.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class RegisterRequestDTO {

    @NotBlank(message = "El número de identificación es obligatorio")
    private String identificacion;

    @NotNull(message = "El tipo de identificación es obligatorio")
    private UUID idTipoIdentificacion;

    @NotBlank(message = "Los nombres son obligatorios")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    private String apellidos;

    @NotBlank(message = "El teléfono es obligatorio")
    private String telefono;

    @NotBlank(message = "La dirección es obligatoria")
    private String direccion;

    @Email(message = "El correo no tiene un formato válido")
    @NotBlank(message = "El correo es obligatorio")
    private String correo;

    @NotBlank(message = "La contraseña es obligatoria")
    private String clave;

    @NotNull(message = "El rol es obligatorio")
    private BigDecimal rol;

    @NotNull(message = "La entidad educativa es obligatoria")
    private UUID idEntidadEducativa;

    @NotNull(message = "La entidad de servicio social es obligatoria")
    private UUID idEntidadSs;
}
