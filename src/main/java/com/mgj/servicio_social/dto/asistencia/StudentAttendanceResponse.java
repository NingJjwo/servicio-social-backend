package com.mgj.servicio_social.dto.asistencia;

import com.mgj.servicio_social.model.ActividadEstudiante;
import com.mgj.servicio_social.model.ModeloGenerico;
import com.mgj.servicio_social.model.PostulacionEstudiante;

import java.util.UUID;

public record StudentAttendanceResponse(
        UUID idEstudiante,
        String nombres,
        String apellidos,
        String identificacion,
        Boolean asistencia,
        String estadoValidation) implements ModeloGenerico {

    public static StudentAttendanceResponse from(PostulacionEstudiante postulacion,
                                                 ActividadEstudiante registro) {
        return new StudentAttendanceResponse(
                postulacion.getEstudiante().getId(),
                postulacion.getEstudiante().getNombres(),
                postulacion.getEstudiante().getApellidos(),
                postulacion.getEstudiante().getIdentificacion(),
                registro != null ? registro.asistio() : false,
                registro != null ? "REGISTRADA" : "PENDIENTE");
    }
}
