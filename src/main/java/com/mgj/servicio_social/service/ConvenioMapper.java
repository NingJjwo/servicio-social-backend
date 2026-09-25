package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.convenioDTO.ConvenioDetalleDTO;
import com.mgj.servicio_social.dto.convenioDTO.ConvenioResumenDTO;
import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Municipio;
import com.mgj.servicio_social.model.enums.EstadoConvenio;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Function;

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
        if (c.getFechaFin().isBefore(hoy.plusDays(ConvenioService.RENEWAL_NOTICE_DAYS))) {
            return EstadoConvenio.POR_RENOVAR;
        }
        return EstadoConvenio.ACTIVO;
    }

    public ConvenioResumenDTO toResumenDTO(Convenio c) {
        if (c == null || c.getId() == null) {
            return null;
        }

        Entidad ss = c.getEntidadSs();
        return new ConvenioResumenDTO(
                c.getId().getId(),
                c.getId().getIdEntEdu(),
                c.getId().getIdEntSs(),
                contractLabel(c),
                c.getFechaInicio(),
                c.getFechaFin(),
                Boolean.TRUE.equals(c.getActivo()),
                calcularEstado(c),
                nombreEntidad(ss),
                nombreEntidad(c.getEntidadEducativa()),
                municipioEntidad(ss),
                campoEntidad(ss, Entidad::getTipo),
                imagenEntidad(ss),
                ofertaEntidadService.contarCuposDisponibles(c.getId().getIdEntSs())
        );
    }

    public ConvenioDetalleDTO toDetalleDTO(Convenio c) {
        Entidad ss = c.getEntidadSs();
        return new ConvenioDetalleDTO(
                c.getId().getId(),
                c.getId().getIdEntEdu(),
                c.getId().getIdEntSs(),
                contractLabel(c),
                c.getFechaInicio(),
                c.getFechaFin(),
                Boolean.TRUE.equals(c.getActivo()),
                calcularEstado(c),
                c.getUrlDocumento(),
                nombreEntidad(ss),
                campoEntidad(ss, Entidad::getNit),
                campoEntidad(ss, Entidad::getDireccion),
                campoEntidad(ss, Entidad::getTelefono),
                campoEntidad(ss, Entidad::getTipo),
                municipioEntidad(ss),
                campoEntidad(ss, Entidad::getRepresentanteLegal),
                imagenEntidad(ss),
                nombreEntidad(c.getEntidadEducativa()),
                c.getResponsable(),
                c.getCorreoResponsable(),
                c.getTelefonoResponsable(),
                ofertaEntidadService.contarCuposDisponibles(c.getId().getIdEntSs())
        );
    }

    private String contractLabel(Convenio c) {
        return Optional.ofNullable(c.getContrato()).filter(s -> !s.isBlank()).orElse("S/N");
    }

    private String nombreEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad).map(Entidad::getNombre).orElse("N/A");
    }

    private String municipioEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad)
                .map(Entidad::getMunicipio)
                .map(Municipio::getNombre)
                .orElse("N/A");
    }

    private String imagenEntidad(Entidad entidad) {
        return Optional.ofNullable(entidad)
                .map(Entidad::getImage)
                .map(imageService::getImageUrl)
                .orElse(null);
    }

    private String campoEntidad(Entidad entidad, Function<Entidad, String> extractor) {
        return Optional.ofNullable(entidad).map(extractor).orElse("N/A");
    }
}

