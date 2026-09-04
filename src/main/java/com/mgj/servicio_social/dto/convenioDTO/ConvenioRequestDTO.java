package com.mgj.servicio_social.dto.convenioDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record ConvenioRequestDTO(

                @NotNull(message = "La entidad educativa es obligatoria") UUID idEntEdu,

                @NotNull(message = "La entidad receptora es obligatoria") UUID idEntSs,

                String contrato,

                @NotNull(message = "La fecha de inicio es obligatoria") LocalDate fechaInicio,

                @NotNull(message = "La fecha de fin es obligatoria") LocalDate fechaFin,

                String urlDocumento,

                String responsable,
                String correoResponsable,
                String telefonoResponsable) {
}
