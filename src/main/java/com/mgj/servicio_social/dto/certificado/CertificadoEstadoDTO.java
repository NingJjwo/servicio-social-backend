package com.mgj.servicio_social.dto.certificado;

import com.mgj.servicio_social.model.ModeloGenerico;

public record CertificadoEstadoDTO(
        boolean habilitado,
        double porcentaje,
        double horasValidadas,
        double horasRequeridas,
        String mensaje
) implements ModeloGenerico {}
