package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.evaluacion.EvaluacionPayload;
import com.mgj.servicio_social.model.EvaluacionRetroalimentacion;
import com.mgj.servicio_social.model.enums.TipoEvaluador;

import java.util.UUID;

public abstract class BaseEvaluacionMapper implements EvaluacionMapper {

    @Override
    public final TipoEvaluador tipo() {
        return tipoEvaluador();
    }

    @Override
    public EvaluacionRetroalimentacion toEntity(UUID postulacionId, EvaluacionPayload payload) {
        return EvaluacionRetroalimentacion.builder()
                .postulacionId(postulacionId)
                .tipoEvaluador(tipoEvaluador())
                .criterio1(payload.getCriterio1())
                .criterio2(payload.getCriterio2())
                .criterio3(payload.getCriterio3())
                .comentario(payload.getComentario())
                .build();
    }

    protected abstract TipoEvaluador tipoEvaluador();
}