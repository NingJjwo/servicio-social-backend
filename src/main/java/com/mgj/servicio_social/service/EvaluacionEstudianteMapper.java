package com.mgj.servicio_social.service;

import com.mgj.servicio_social.model.enums.TipoEvaluador;

import org.springframework.stereotype.Component;

@Component
public class EvaluacionEstudianteMapper extends BaseEvaluacionMapper {

    @Override
    protected TipoEvaluador tipoEvaluador() {
        return TipoEvaluador.ESTUDIANTE;
    }
}