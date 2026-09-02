package com.mgj.servicio_social.dto.evaluacion;

import com.mgj.servicio_social.model.enums.TipoEvaluador;

public interface EvaluacionPayload {

    TipoEvaluador getTipo();

    int getCriterio1();

    int getCriterio2();

    int getCriterio3();

    String getComentario();
}
