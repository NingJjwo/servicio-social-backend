package com.mgj.servicio_social.dto.evaluacion;

import com.mgj.servicio_social.model.enums.TipoEvaluador;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EvaluacionEstudianteDTO(
        @NotNull(message = "La calificación de acompañamiento es obligatoria")
        @Min(value = 1, message = "La calificación mínima es 1")
        @Max(value = 5, message = "La calificación máxima es 5")
        Integer acompaniamiento,

        @NotNull(message = "La calificación de aprendizaje es obligatoria")
        @Min(value = 1, message = "La calificación mínima es 1")
        @Max(value = 5, message = "La calificación máxima es 5")
        Integer aprendizaje,

        @NotNull(message = "La calificación de logística es obligatoria")
        @Min(value = 1, message = "La calificación mínima es 1")
        @Max(value = 5, message = "La calificación máxima es 5")
        Integer logistica,

        @Size(max = 1000, message = "El comentario no puede superar los 1000 caracteres")
        String comentario
) implements EvaluacionPayload {

    @Override
    public TipoEvaluador getTipo() {
        return TipoEvaluador.ESTUDIANTE;
    }

    @Override
    public int getCriterio1() {
        return acompaniamiento;
    }

    @Override
    public int getCriterio2() {
        return aprendizaje;
    }

    @Override
    public int getCriterio3() {
        return logistica;
    }

    @Override
    public String getComentario() {
        return comentario;
    }
}
