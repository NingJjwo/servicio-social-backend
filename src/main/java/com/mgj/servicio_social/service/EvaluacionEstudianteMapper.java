package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.evaluacion.EvaluacionPayload;
import com.mgj.servicio_social.model.EvaluacionRetroalimentacion;
import com.mgj.servicio_social.model.enums.TipoEvaluador;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class EvaluacionEstudianteMapper implements EvaluacionMapper {

    @Override
    public TipoEvaluador tipo() {
        return TipoEvaluador.ESTUDIANTE;
    }

    @Override
    public EvaluacionRetroalimentacion toEntity(UUID postulacionId, EvaluacionPayload payload) {
        return EvaluacionRetroalimentacion.builder()
                .postulacionId(postulacionId)
                .tipoEvaluador(TipoEvaluador.ESTUDIANTE)
                .criterio1(payload.getCriterio1())
                .criterio2(payload.getCriterio2())
                .criterio3(payload.getCriterio3())
                .comentario(payload.getComentario())
                .build();
    }
}
