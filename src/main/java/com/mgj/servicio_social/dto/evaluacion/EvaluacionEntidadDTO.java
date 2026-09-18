package com.mgj.servicio_social.dto.evaluacion;

import com.mgj.servicio_social.model.enums.TipoEvaluador;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EvaluacionEntidadDTO(
        @NotNull(message = "La calificación de compromiso es obligatoria")
        @Min(value = 1, message = "La calificación mínima es 1")
        @Max(value = 5, message = "La calificación máxima es 5")
        Integer compromiso,

        @NotNull(message = "La calificación de puntualidad es obligatoria")
        @Min(value = 1, message = "La calificación mínima es 1")
        @Max(value = 5, message = "La calificación máxima es 5")
        Integer puntualidad,

        @NotNull(message = "La calificación de desempeño es obligatoria")
        @Min(value = 1, message = "La calificación mínima es 1")
        @Max(value = 5, message = "La calificación máxima es 5")
        Integer desempenio,

        @Size(max = 1000, message = "El comentario no puede superar los 1000 caracteres")
        String comentario
) implements EvaluacionPayload {

    @Override
    public TipoEvaluador getTipo() {
        return TipoEvaluador.ENTIDAD;
    }

    @Override
    public int getCriterio1() {
        return compromiso;
    }

    @Override
    public int getCriterio2() {
        return puntualidad;
    }

    @Override
    public int getCriterio3() {
        return desempenio;
    }

    @Override
    public String getComentario() {
        return comentario;
    }
}
