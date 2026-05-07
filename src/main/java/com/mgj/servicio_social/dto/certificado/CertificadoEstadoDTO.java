package com.mgj.servicio_social.dto.certificado;

public record CertificadoEstadoDTO(
        boolean habilitado,
        double porcentaje,
        double horasValidadas,
        double horasRequeridas,
        String mensaje
) {}
