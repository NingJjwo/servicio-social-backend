package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.privacy.ConsentimientoRequestDTO;
import com.mgj.servicio_social.dto.privacy.SolicitudAccionDTO;
import com.mgj.servicio_social.model.PoliticaPrivacidad;
import com.mgj.servicio_social.model.PrivacidadTrazabilidad;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.UsuarioConsentimiento;
import com.mgj.servicio_social.repository.PoliticaPrivacidadRepository;
import com.mgj.servicio_social.repository.PrivacidadTrazabilidadRepository;
import com.mgj.servicio_social.repository.UsuarioConsentimientoRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class PrivacyService {

    private final EmailService emailService;
    private final AuditoriaService auditoriaService;

    private final PoliticaPrivacidadRepository politicaRepository;
    private final UsuarioConsentimientoRepository consentimientoRepository;
    private final PrivacidadTrazabilidadRepository trazabilidadRepository;
    private final UsuarioRepository usuarioRepository;

    @Transactional(readOnly = true)
    public PoliticaPrivacidad getPoliticaActual() {
        return politicaRepository.findFirstByActivoTrueOrderByVersionDesc()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay una política de privacidad activa."));
    }

    @Transactional
    public void registrarConsentimiento(UUID usuarioId, String ip, ConsentimientoRequestDTO request) {
        registrarConsentimiento(usuarioId, request.idPolitica(), request.esMenor(), request.acudienteNombre(), ip);
    }

    @Transactional
    public void registrarConsentimiento(UUID usuarioId, UUID politicaId, Boolean esMenor, String acudienteNombre, String ip) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        PoliticaPrivacidad politica = politicaRepository.findById(politicaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Política no encontrada"));

        guardarConsentimiento(usuario, politica, esMenor, acudienteNombre, ip);
    }

    @Transactional(readOnly = true)
    public boolean necesitaReaceptacion(UUID usuarioId) {
        return usuarioRepository.findById(usuarioId)
                .flatMap(usuario -> politicaRepository.findFirstByActivoTrueOrderByVersionDesc()
                        .filter(actual -> !aceptoPolitica(usuario, actual)))
                .isPresent();
    }

    @Transactional
    public void solicitarAccion(UUID usuarioId, SolicitudAccionDTO request) {
        solicitarAccion(usuarioId, request.accion(), request.detalle());
    }

    @Transactional
    public void solicitarAccion(UUID usuarioId, String accion, String detalle) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        PrivacidadTrazabilidad traza = PrivacidadTrazabilidad.builder()
                .usuario(usuario)
                .accion(accion)
                .detalle(detalle)
                .build();

        trazabilidadRepository.save(traza);

        if ("ELIMINACION".equals(accion) || "RECTIFICACION".equals(accion)) {
            emailService.enviarNotificacionDPO(usuario.getCorreo(), accion, detalle);
        }

        log.info("[Privacy] Solicitud de {} registrada para usuario {}", accion, usuarioId);
    }

    @Transactional
    public Map<String, Object> generarReporteDatos(UUID usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        Map<String, Object> reporte = new HashMap<>();
        Map<String, Object> datosPersonales = new HashMap<>();

        datosPersonales.put("identificacion", usuario.getIdentificacion());
        datosPersonales.put("nombres", usuario.getNombres());
        datosPersonales.put("apellidos", usuario.getApellidos());
        datosPersonales.put("correo", usuario.getCorreo());
        datosPersonales.put("telefono", usuario.getTelefono());
        datosPersonales.put("direccion", usuario.getDireccion());
        datosPersonales.put("genero", usuario.getGenero());
        datosPersonales.put("fechaNacimiento", usuario.getFechaNacimiento() != null ? usuario.getFechaNacimiento().toString() : "N/A");

        reporte.put("datosPersonales", datosPersonales);

        solicitarAccion(usuarioId, "DESCARGA", "Descarga de reporte de datos personales");

        return reporte;
    }

    @Transactional
    public void anonimizarUsuario(UUID usuarioId) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        String dummy = "ANONIMO_" + usuarioId.toString().substring(0, 8);

        usuario.setNombres("Usuario");
        usuario.setApellidos("Anonimizado");
        usuario.setIdentificacion("00000000");
        usuario.setCorreo(dummy + "@anonimo.com");
        usuario.setTelefono("0000000000");
        usuario.setDireccion("N/A");
        usuario.setActivo(false);

        usuarioRepository.save(usuario);

        solicitarAccion(usuarioId, "ANONIMIZACION", "Proceso automático de anonimización por expiración/graduación");
        auditoriaService.registrar(usuarioId, "EDICION",
                "Usuario anonimizado id=" + usuarioId);
        log.info("[Privacy] Usuario {} anonimizado correctamente", usuarioId);
    }

    private boolean aceptoPolitica(Usuario usuario, PoliticaPrivacidad politica) {
        UUID ultimaAceptada = usuario.getIdUltimaPoliticaAceptada();
        return ultimaAceptada != null && ultimaAceptada.equals(politica.getId());
    }

    private void guardarConsentimiento(Usuario usuario, PoliticaPrivacidad politica, Boolean esMenor,
                                       String acudienteNombre, String ip) {
        UsuarioConsentimiento consentimiento = UsuarioConsentimiento.builder()
                .usuario(usuario)
                .politica(politica)
                .esMenor(esMenor)
                .acudienteNombre(acudienteNombre)
                .ipDireccion(ip)
                .build();

        consentimientoRepository.save(consentimiento);

        usuario.setIdUltimaPoliticaAceptada(politica.getId());
        usuarioRepository.save(usuario);

        auditoriaService.registrar(usuario.getId(), "CREACION",
                "Consentimiento de privacidad registrado: politica=" + politica.getId()
                + ", usuario=" + usuario.getId());
        log.info("[Privacy] Consentimiento registrado para usuario {} (Política v{})", usuario.getId(), politica.getVersion());
    }
}