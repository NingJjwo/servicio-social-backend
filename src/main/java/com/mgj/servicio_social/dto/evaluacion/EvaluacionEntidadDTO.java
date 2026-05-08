package com.mgj.servicio_social.dto.evaluacion;

import com.mgj.servicio_social.model.enums.TipoEvaluador;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public class EvaluacionEntidadDTO implements EvaluacionPayload {

    @NotNull(message = "La calificación de compromiso es obligatoria")
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    private Integer compromiso;

    @NotNull(message = "La calificación de puntualidad es obligatoria")
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    private Integer puntualidad;

    @NotNull(message = "La calificación de desempeño es obligatoria")
    @Min(value = 1, message = "La calificación mínima es 1")
    @Max(value = 5, message = "La calificación máxima es 5")
    private Integer desempenio;

    @Size(max = 1000, message = "El comentario no puede superar los 1000 caracteres")
    private String comentario;

    @Override public TipoEvaluador getTipo()       { return TipoEvaluador.ENTIDAD;  }
    @Override public int            getCriterio1() { return compromiso;  }
    @Override public int            getCriterio2() { return puntualidad; }
    @Override public int            getCriterio3() { return desempenio;  }
}
