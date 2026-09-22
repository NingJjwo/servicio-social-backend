package com.mgj.servicio_social.dto.convenioDTO;

import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.enums.EstadoConvenio;

import java.time.LocalDate;
import java.util.UUID;

public record ConvenioDetalleDTO(
                UUID id,
                UUID idEntEdu,
                UUID idEntSs,
                String contrato,
                LocalDate fechaInicio,
                LocalDate fechaFin,
                boolean activo,
                EstadoConvenio estadoConvenio,
                String urlDocumento,
                String nombreEntidadSs,
                String nitEntidadSs,
                String direccionEntidadSs,
                String telefonoEntidadSs,
                String tipoEntidadSs,
                String municipioEntidadSs,
                String representanteLegalEntidadSs,
                String imageEntidadSs,
                String nombreEntidadEdu,
                String responsable,
                String correoResponsable,
                String telefonoResponsable,

                int cuposDisponibles) implements ModeloGenerico {
}
