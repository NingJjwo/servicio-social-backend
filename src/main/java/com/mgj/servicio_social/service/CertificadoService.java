package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.dto.certificado.TrazabilidadDTO;
import com.mgj.servicio_social.event.CertificadoDisponibleEvent;
import com.mgj.servicio_social.export.CertificadoPdfExporter;
import com.mgj.servicio_social.model.CertificadoTrazabilidad;
import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.model.enums.EstadoPostulacion;
import com.mgj.servicio_social.repository.ActividadEstudianteRepository;
import com.mgj.servicio_social.repository.CertificadoTrazabilidadRepository;
import com.mgj.servicio_social.repository.ConfiguracionRepository;
import com.mgj.servicio_social.repository.ConvenioRepository;
import com.mgj.servicio_social.repository.PostulacionEstudianteRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

@Slf4j
@Service
@RequiredArgsConstructor
public class CertificadoService {

    public static final String EVENTO_GENERADO = "CERTIFICADO_GENERADO";
    public static final String EVENTO_REIMPRESO = "CERTIFICADO_REIMPRESO";
    public static final String EVENTO_VALIDADO = "VALIDADO_INSTITUCION";

    private static final String CLAVE_META_HORAS = "META_HORAS_SS";
    private static final double META_HORAS_DEFAULT = 80.0;

    private final ApplicationEventPublisher eventPublisher;
    private final CertificadoPdfExporter certificadoPdfExporter;

    private final UsuarioRepository usuarioRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final CertificadoTrazabilidadRepository trazabilidadRepository;
    private final PostulacionEstudianteRepository postulacionRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final ConvenioRepository convenioRepository;

    @Transactional(readOnly = true)
    public CertificadoEstadoDTO getEstado(UUID estudianteId) {
        double meta = obtenerMetaHoras();
        double validadas = obtenerHorasValidadas(estudianteId);
        double porcentaje = Math.min(100.0, Math.round((validadas / meta * 100.0) * 10.0) / 10.0);
        boolean habilitado = validadas >= meta;

        String mensaje = habilitado
                ? "Has completado " + (int) validadas + " horas. ¡Puedes descargar tu certificado!"
                : "Llevas " + validadas + " de " + (int) meta + " horas requeridas (" + porcentaje + "%).";

        log.info("[Certificado] Estado certificado estudiante={} horas={} meta={} habilitado={}",
                estudianteId, validadas, meta, habilitado);

        return new CertificadoEstadoDTO(habilitado, porcentaje, validadas, meta, mensaje);
    }

    @Transactional
    public byte[] generarCertificadoPdf(UUID estudianteId, String generadoPor) {
        CertificadoEstadoDTO estado = getEstado(estudianteId);
        if (!estado.habilitado()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "No puedes descargar el certificado aún. " + estado.mensaje());
        }

        Usuario estudiante = usuarioRepository.findById(estudianteId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudiante no encontrado"));

        boolean yaGenero = trazabilidadRepository.existsByEstudianteIdAndEvento(estudianteId, EVENTO_GENERADO);
        String evento = yaGenero ? EVENTO_REIMPRESO : EVENTO_GENERADO;
        String nombreArchivo = generarNombreArchivo(estudiante);

        byte[] pdfBytes = generarPdf(estudiante, estado, generadoPor);

        registrarTrazabilidad(estudianteId, evento, generadoPor, nombreArchivo);
        publicarEventoDisponible(estudiante, evento, generadoPor);
        return pdfBytes;
    }

    @Transactional
    public void validarCertificado(UUID estudianteId, String coordinadorId) {
        List<PostulacionEstudiante> postulaciones = postulacionRepository
                .findByEstudiante_IdAndEstado(estudianteId, true);

        if (postulaciones.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No se encontró la postulación activa del estudiante.");
        }

        postulaciones.forEach(p -> p.setEstado(false));
        postulacionRepository.saveAll(postulaciones);

        registrarTrazabilidad(estudianteId, EVENTO_VALIDADO, coordinadorId, null);

        Usuario estudiante = usuarioRepository.findById(estudianteId).orElse(null);
        if (estudiante == null) {
            return;
        }
        publicarEventoDisponible(estudiante, EVENTO_VALIDADO, coordinadorId);
    }

    @Transactional(readOnly = true)
    public List<TrazabilidadDTO> getTrazabilidad(UUID estudianteId) {
        return trazabilidadRepository
                .findByEstudianteIdOrderByFechaEventoDesc(estudianteId)
                .stream()
                .map(t -> new TrazabilidadDTO(
                        t.getId(),
                        t.getEvento(),
                        t.getFechaEvento(),
                        t.getGeneradoPor(),
                        t.getArchivoNombre()))
                .toList();
    }

    private byte[] generarPdf(Usuario estudiante, CertificadoEstadoDTO estado, String generadoPor) {
        Entidad entSsObj = resolverEntidadSs(estudiante);
        String nombrePlaza = resolverNombrePlaza(estudiante);
        String representanteSs = obtenerNombreRepresentanteSs(entSsObj);
        String coordinadorEdu = obtenerNombreCoordinadorEdu(estudiante.getEntidadEducativa(), generadoPor);
        return certificadoPdfExporter.export(
                estudiante, estado, entSsObj, nombrePlaza, representanteSs, coordinadorEdu, generadoPor);
    }

    private String resolverNombrePlaza(Usuario estudiante) {
        List<PostulacionEstudiante> postulaciones = postulacionRepository.findByEstudianteId(estudiante.getId());
        return postulaciones.stream()
                .filter(p -> p.getOfertaEntidad() != null && p.getOfertaEntidad().getNombre() != null)
                .filter(p -> Boolean.TRUE.equals(p.getEstado()) || p.getFechaAceptado() != null)
                .map(p -> p.getOfertaEntidad().getNombre())
                .findFirst()
                .or(() -> postulaciones.stream()
                        .filter(p -> p.getOfertaEntidad() != null && p.getOfertaEntidad().getNombre() != null)
                        .map(p -> p.getOfertaEntidad().getNombre())
                        .findFirst())
                .orElse("Servicio Social Estudiantil");
    }

    private String generarNombreArchivo(Usuario estudiante) {
        return "certificado_" + estudiante.getIdentificacion() + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".pdf";
    }

    private void registrarTrazabilidad(UUID estudianteId, String evento, String generadoPor, String archivoNombre) {
        CertificadoTrazabilidad traza = CertificadoTrazabilidad.builder()
                .estudianteId(estudianteId)
                .evento(evento)
                .fechaEvento(LocalDateTime.now())
                .generadoPor(generadoPor)
                .archivoNombre(archivoNombre)
                .build();
        trazabilidadRepository.save(traza);

        log.info("[Certificado] {} registro trazabilidad para estudiante={}", evento, estudianteId);
    }

    private void publicarEventoDisponible(Usuario estudiante, String evento, String generadoPor) {
        eventPublisher.publishEvent(new CertificadoDisponibleEvent(this, estudiante, evento, generadoPor));
    }

    private double obtenerMetaHoras() {
        return configuracionRepository.findByClave(CLAVE_META_HORAS)
                .map(c -> {
                    try {
                        return Double.parseDouble(c.getValor());
                    } catch (NumberFormatException e) {
                        log.warn("[Certificado] Valor inválido en configuración META_HORAS_SS: '{}'. Se usará {}",
                                c.getValor(), META_HORAS_DEFAULT);
                        return META_HORAS_DEFAULT;
                    }
                })
                .orElse(META_HORAS_DEFAULT);
    }

    private double obtenerHorasValidadas(UUID estudianteId) {
        BigDecimal horas = actividadEstudianteRepository.sumHorasValidadasByEstudianteId(estudianteId);
        return horas != null ? horas.doubleValue() : 0.0;
    }

    private Entidad resolverEntidadSs(Usuario estudiante) {
        if (estudiante.getEntidadSs() != null) {
            return estudiante.getEntidadSs();
        }
        List<PostulacionEstudiante> postulaciones = postulacionRepository.findByEstudianteId(estudiante.getId());
        return buscarEntidadAceptada(postulaciones)
                .or(() -> buscarPrimeraEntidadDePostulaciones(postulaciones))
                .orElse(null);
    }

    private Optional<Entidad> buscarEntidadAceptada(List<PostulacionEstudiante> postulaciones) {
        return postulaciones.stream()
                .filter(p -> p.estadoActual() == EstadoPostulacion.ACEPTADA)
                .filter(this::tieneEntidadAsignada)
                .map(p -> p.getOfertaEntidad().getEntidad())
                .findFirst();
    }

    private Optional<Entidad> buscarPrimeraEntidadDePostulaciones(List<PostulacionEstudiante> postulaciones) {
        return postulaciones.stream()
                .filter(this::tieneEntidadAsignada)
                .map(p -> p.getOfertaEntidad().getEntidad())
                .findFirst();
    }

    private boolean tieneEntidadAsignada(PostulacionEstudiante p) {
        return p.getOfertaEntidad() != null && p.getOfertaEntidad().getEntidad() != null;
    }

    private String obtenerNombreRepresentanteSs(Entidad entidadSs) {
        return Optional.ofNullable(entidadSs)
                .map(Entidad::getRepresentanteLegal)
                .map(String::trim)
                .filter(Predicate.not(String::isBlank))
                .or(() -> buscarRepresentanteUsuarioActivo(entidadSs))
                .or(() -> buscarResponsableConvenio(entidadSs))
                .orElse(null);
    }

    private Optional<String> buscarRepresentanteUsuarioActivo(Entidad entidadSs) {
        return Optional.ofNullable(entidadSs)
                .map(Entidad::getId)
                .flatMap(id -> usuarioRepository.findByEntidadSs_Id(id).stream()
                        .filter(u -> Boolean.TRUE.equals(u.getActivo()))
                        .map(this::buildNombreCompleto)
                        .filter(Predicate.not(String::isBlank))
                        .findFirst());
    }

    private Optional<String> buscarResponsableConvenio(Entidad entidadSs) {
        return Optional.ofNullable(entidadSs)
                .map(Entidad::getId)
                .flatMap(id -> convenioRepository.findByEntidadSs_Id(id).stream()
                        .map(Convenio::getResponsable)
                        .filter(r -> r != null && !r.isBlank())
                        .map(String::trim)
                        .findFirst());
    }

    private String obtenerNombreCoordinadorEdu(Entidad entidadEdu, String generadoPor) {
        return buscarCoordinadorDeEntidad(entidadEdu)
                .or(() -> buscarRepresentanteLegal(entidadEdu))
                .or(() -> buscarPorGenerador(generadoPor))
                .or(this::buscarCualquierCoordinador)
                .orElse(null);
    }

    private Optional<String> buscarCoordinadorDeEntidad(Entidad entidadEdu) {
        return Optional.ofNullable(entidadEdu)
                .map(Entidad::getId)
                .flatMap(id -> usuarioRepository.findByEntidadEducativa_Id(id).stream()
                        .filter(this::isCoordinadorEdu)
                        .map(this::buildNombreCompleto)
                        .filter(Predicate.not(String::isBlank))
                        .findFirst());
    }

    private Optional<String> buscarRepresentanteLegal(Entidad entidadEdu) {
        return Optional.ofNullable(entidadEdu)
                .map(Entidad::getRepresentanteLegal)
                .map(String::trim)
                .filter(Predicate.not(String::isBlank));
    }

    private Optional<String> buscarPorGenerador(String generadoPor) {
        return Optional.ofNullable(generadoPor)
                .filter(Predicate.not(String::isBlank))
                .flatMap(email -> usuarioRepository.findByCorreo(email)
                        .or(() -> usuarioRepository.findByCorreoIgnoreCase(email)))
                .filter(u -> u.getGrado() == null)
                .map(this::buildNombreCompleto)
                .filter(Predicate.not(String::isBlank));
    }

    private Optional<String> buscarCualquierCoordinador() {
        return usuarioRepository.findByActivo(true).stream()
                .filter(u -> u.getEntidadEducativa() != null && isCoordinadorEdu(u))
                .map(this::buildNombreCompleto)
                .filter(Predicate.not(String::isBlank))
                .findFirst();
    }

    private boolean isCoordinadorEdu(Usuario u) {
        return Boolean.TRUE.equals(u.getActivo()) && u.getGrado() == null && u.getEntidadSs() == null;
    }

    private String buildNombreCompleto(Usuario u) {
        String nombres = u.getNombres() != null ? u.getNombres() : "";
        String apellidos = u.getApellidos() != null ? u.getApellidos() : "";
        return (nombres + " " + apellidos).trim();
    }
}