package com.mgj.servicio_social.event.listener;

import com.mgj.servicio_social.event.AsistenciaInjustificadaEvent;
import com.mgj.servicio_social.model.Actividad;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.ActividadRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import com.mgj.servicio_social.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class AsistenciaEventListener {

    private final EmailService emailService;
    private final UsuarioRepository usuarioRepository;
    private final ActividadRepository actividadRepository;

    @Async
    @EventListener
    public void handleAsistenciaInjustificada(AsistenciaInjustificadaEvent event) {
        Usuario estudiante = usuarioRepository.findById(event.getIdEstudiante()).orElse(null);
        Actividad actividad = actividadRepository.findById(event.getIdActividad()).orElse(null);

        if (estudiante != null && actividad != null) {
            Map<String, Object> variables = new HashMap<>();
            variables.put("estudiante", estudiante.getNombres() + " " + estudiante.getApellidos());
            variables.put("actividad", actividad.getTitulo());
            variables.put("fecha", actividad.getHoraInicio().toString());

            emailService.sendEmail(estudiante.getCorreo(), "Inasistencia Injustificada Registrada", "inasistencia-estudiante", variables);

            if (estudiante.getEntidadEducativa() != null) {
                usuarioRepository.findByEntidadEducativa_Id(estudiante.getEntidadEducativa().getId()).stream()
                    .filter(u -> u.getEntidadSs() == null && u.getGrado() == null)
                    .forEach(coordinador ->
                        emailService.sendEmail(coordinador.getCorreo(), "Alerta: Inasistencia de Estudiante", "inasistencia-coordinador", variables)
                    );
            }
        }
    }
}
