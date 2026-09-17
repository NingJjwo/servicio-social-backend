package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.convenioDTO.ConvenioDetalleDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioResumenDTO;
import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.enums.EstadoConvenio;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ConvenioMapper {

    private final ImageService imageService;
    private final OfertaEntidadService ofertaEntidadService;

    public EstadoConvenio calcularEstado(Convenio c) {
        LocalDate hoy = LocalDate.now();
        if (c.getFechaFin().isBefore(hoy)) {
            return EstadoConvenio.VENCIDO;
        }
        if (c.getFechaFin().isBefore(hoy.plusDays(30))) {
            return EstadoConvenio.POR_RENOVAR;
        }
        return EstadoConvenio.ACTIVO;
    }

    public ConvenioResumenDTO toResumenDTO(Convenio c) {
        if (c == null || c.getId() == null) {
            return null;
        }

        Entidad ss = c.getEntidadSs();
        String nombreSs = Optional.ofNullable(ss).map(Entidad::getNombre).orElse("N/A");
        String tipo = Optional.ofNullable(ss).map(Entidad::getTipo).orElse("N/A");
        String municipio = Optional.ofNullable(ss)
                .map(Entidad::getMunicipio)
                .map(m -> m.getNombre())
                .orElse("N/A");
        String image = Optional.ofNullable(ss)
                .map(Entidad::getImage)
                .map(imageService::getImageUrl)
                .orElse(null);

        String nombreEdu = Optional.ofNullable(c.getEntidadEducativa())
                .map(Entidad::getNombre)
                .orElse("N/A");

        return new ConvenioResumenDTO(
                c.getId().getId(),
                c.getId().getIdEntEdu(),
                c.getId().getIdEntSs(),
                Optional.ofNullable(c.getContrato()).filter(s -> !s.isBlank()).orElse("S/N"),
                c.getFechaInicio(),
                c.getFechaFin(),
                Boolean.TRUE.equals(c.getActivo()),
                calcularEstado(c),
                nombreSs,
                nombreEdu,
                municipio,
                tipo,
                image,
                ofertaEntidadService.contarCuposDisponibles(c.getId().getIdEntSs())
        );
    }

    public ConvenioDetalleDTO toDetalleDTO(Convenio c) {
        Entidad ss = c.getEntidadSs();
        String municipio = Optional.ofNullable(ss)
                .map(Entidad::getMunicipio)
                .map(m -> m.getNombre())
                .orElse("N/A");

        return new ConvenioDetalleDTO(
                c.getId().getId(),
                c.getId().getIdEntEdu(),
                c.getId().getIdEntSs(),
                c.getContrato(),
                c.getFechaInicio(),
                c.getFechaFin(),
                Boolean.TRUE.equals(c.getActivo()),
                calcularEstado(c),
                c.getUrlDocumento(),
                Optional.ofNullable(ss).map(Entidad::getNombre).orElse("N/A"),
                Optional.ofNullable(ss).map(Entidad::getNit).orElse("N/A"),
                Optional.ofNullable(ss).map(Entidad::getDireccion).orElse("N/A"),
                Optional.ofNullable(ss).map(Entidad::getTelefono).orElse("N/A"),
                Optional.ofNullable(ss).map(Entidad::getTipo).orElse("N/A"),
                municipio,
                Optional.ofNullable(ss).map(Entidad::getRepresentanteLegal).orElse("N/A"),
                Optional.ofNullable(ss).map(Entidad::getImage).map(imageService::getImageUrl).orElse(null),
                Optional.ofNullable(c.getEntidadEducativa()).map(Entidad::getNombre).orElse("N/A"),
                c.getResponsable(),
                c.getCorreoResponsable(),
                c.getTelefonoResponsable(),
                ofertaEntidadService.contarCuposDisponibles(c.getId().getIdEntSs())
        );
    }
}
