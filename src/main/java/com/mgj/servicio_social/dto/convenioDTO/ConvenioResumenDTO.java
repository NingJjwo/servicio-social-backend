package com.mgj.servicio_social.dto.convenioDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.enums.EstadoConvenio;

import java.time.LocalDate;
import java.util.UUID;

public record ConvenioResumenDTO(
                UUID id,
                UUID idEntEdu,
                UUID idEntSs,
                String contrato,
                LocalDate fechaInicio,
                LocalDate fechaFin,
                boolean activo,
                EstadoConvenio estadoConvenio,
                String nombreEntidadSs,
                String nombreEntidadEdu,
                String municipioEntidadSs,
                String tipoEntidadSs,
                String imageEntidadSs,
                int cuposDisponibles) implements ModeloGenerico {
}
