package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.evaluacion.EvaluacionPayload;
import com.mgj.servicio_social.model.EvaluacionRetroalimentacion;
import com.mgj.servicio_social.model.enums.TipoEvaluador;

import java.util.UUID;

public interface EvaluacionMapper {

    TipoEvaluador tipo();

    EvaluacionRetroalimentacion toEntity(UUID postulacionId, EvaluacionPayload payload);
}
