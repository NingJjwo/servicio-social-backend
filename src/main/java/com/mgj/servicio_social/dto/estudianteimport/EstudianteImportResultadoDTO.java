package com.mgj.servicio_social.dto.estudianteimport;

import java.util.ArrayList;
import java.util.List;

public record EstudianteImportResultadoDTO(
        int filasProcesadas,
        int creados,
        int omitidos,
        List<ErrorImportacionDTO> errores
) {
    public EstudianteImportResultadoDTO {
        errores = errores != null ? errores : new ArrayList<>();
    }

    public static EstudianteImportResultadoDTO vacio() {
        return new EstudianteImportResultadoDTO(0, 0, 0, new ArrayList<>());
    }

    public record ErrorImportacionDTO(
            int fila,
            String correo,
            String razon
    ) {
    }
}
