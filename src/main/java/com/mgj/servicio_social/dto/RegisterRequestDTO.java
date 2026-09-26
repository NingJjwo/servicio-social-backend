package com.mgj.servicio_social.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

public record RegisterRequestDTO(

        @NotBlank(message = "El número de identificación es obligatorio") String identificacion,

        @NotNull(message = "El tipo de identificación es obligatorio") UUID idTipoIdentificacion,

        @NotBlank(message = "Los nombres son obligatorios") String nombres,

        @NotBlank(message = "Los apellidos son obligatorios") String apellidos,

        @NotBlank(message = "El teléfono es obligatorio") String telefono,

        @NotBlank(message = "La dirección es obligatoria") String direccion,

        @Email(message = "El correo no tiene un formato válido") @NotBlank(message = "El correo es obligatorio") String correo,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres") String clave,

        @NotBlank(message = "El género es obligatorio") String genero,

        UUID idGrado,
        UUID idEntidadEducativa,
        UUID idEntidadSs,

        LocalDate fechaNacimiento,
        Boolean aceptaTerminos,
        String acudienteNombre

) {
    public String correoNormalizado() {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    public boolean aceptaConsentimiento() {
        return Boolean.TRUE.equals(aceptaTerminos);
    }

    public boolean esMenor() {
        return fechaNacimiento() != null
                && fechaNacimiento().plusYears(18).isAfter(LocalDate.now());
    }

    public String rolPredeterminado() {
        if (idEntidadSs() != null) {
            return "Entidad";
        }
        if (idGrado() == null && idEntidadEducativa() != null) {
            return "Coordinador";
        }
        return "Estudiante";
    }
}
