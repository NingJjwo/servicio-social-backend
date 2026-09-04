package com.mgj.servicio_social.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.dto.certificado.TrazabilidadDTO;
import com.mgj.servicio_social.event.CertificadoDisponibleEvent;
import com.mgj.servicio_social.model.CertificadoTrazabilidad;
import com.mgj.servicio_social.model.Convenio;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.PostulacionEstudiante;
import com.mgj.servicio_social.model.Usuario;
import com.mgj.servicio_social.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CertificadoService {

    private static final String CLAVE_META_HORAS    = "META_HORAS_SS";
    private static final double META_HORAS_DEFAULT  = 80.0;

    public static final String EVENTO_GENERADO      = "CERTIFICADO_GENERADO";
    public static final String EVENTO_REIMPRESO     = "CERTIFICADO_REIMPRESO";
    public static final String EVENTO_VALIDADO      = "VALIDADO_INSTITUCION";

    private final UsuarioRepository                 usuarioRepository;
    private final ActividadEstudianteRepository     actividadEstudianteRepository;
    private final CertificadoTrazabilidadRepository trazabilidadRepository;
    private final PostulacionEstudianteRepository   postulacionRepository;
    private final ConfiguracionRepository           configuracionRepository;
    private final ConvenioRepository                convenioRepository;
    private final ApplicationEventPublisher         eventPublisher;

    @Transactional(readOnly = true)
    public CertificadoEstadoDTO getEstado(UUID estudianteId) {
        verificarEstudianteExiste(estudianteId);

        double meta        = obtenerMetaHoras();
        double validadas   = obtenerHorasValidadas(estudianteId);
        double porcentaje  = Math.min(100.0, Math.round((validadas / meta * 100.0) * 10.0) / 10.0);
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
        String evento    = yaGenero ? EVENTO_REIMPRESO : EVENTO_GENERADO;

        String nombreArchivo = "certificado_" + estudiante.getIdentificacion() + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm")) + ".pdf";

        byte[] pdfBytes = buildPdf(estudiante, estado, generadoPor);

        CertificadoTrazabilidad traza = CertificadoTrazabilidad.builder()
                .estudianteId(estudianteId)
                .evento(evento)
                .fechaEvento(LocalDateTime.now())
                .generadoPor(generadoPor)
                .archivoNombre(nombreArchivo)
                .build();
        trazabilidadRepository.save(traza);

        log.info("[Certificado] {} registro trazabilidad para estudiante={}", evento, estudianteId);

        eventPublisher.publishEvent(new CertificadoDisponibleEvent(this, estudiante, evento, generadoPor));
        return pdfBytes;
    }

    @Transactional
    public void validarCertificado(UUID estudianteId, String coordinadorId) {
        verificarEstudianteExiste(estudianteId);

        List<PostulacionEstudiante> postulaciones = postulacionRepository
                .findByEstudiante_IdAndEstado(estudianteId, true);

        if (postulaciones.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No se encontró la postulación activa del estudiante.");
        }

        postulaciones.forEach(p -> p.setEstado(false));
        postulacionRepository.saveAll(postulaciones);

        CertificadoTrazabilidad traza = CertificadoTrazabilidad.builder()
                .estudianteId(estudianteId)
                .evento(EVENTO_VALIDADO)
                .fechaEvento(LocalDateTime.now())
                .generadoPor(coordinadorId)
                .archivoNombre(null)
                .build();
        trazabilidadRepository.save(traza);

        log.info("[Certificado] Certificado VALIDADO por coordinador={} para estudiante={}", coordinadorId, estudianteId);

        Usuario estudiante = usuarioRepository.findById(estudianteId).orElse(null);
        if (estudiante != null) {
            eventPublisher.publishEvent(new CertificadoDisponibleEvent(this, estudiante, EVENTO_VALIDADO, coordinadorId));
        }
    }

    @Transactional(readOnly = true)
    public List<TrazabilidadDTO> getTrazabilidad(UUID estudianteId) {
        verificarEstudianteExiste(estudianteId);
        return trazabilidadRepository
                .findByEstudianteIdOrderByFechaEventoDesc(estudianteId)
                .stream()
                .map(t -> new TrazabilidadDTO(
                        t.getId(),
                        t.getEvento(),
                        t.getFechaEvento(),
                        t.getGeneradoPor(),
                        t.getArchivoNombre()))
                .collect(Collectors.toList());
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

    private void verificarEstudianteExiste(UUID estudianteId) {
        if (!usuarioRepository.existsById(estudianteId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudiante no encontrado: " + estudianteId);
        }
    }

    private byte[] buildPdf(Usuario estudiante, CertificadoEstadoDTO estado, String generadoPor) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Document document = new Document(PageSize.A4);
            PdfWriter writer  = PdfWriter.getInstance(document, out);

            writer.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter w, Document doc) {
                    PdfContentByte cb = w.getDirectContent();
                    String fechaHora  = LocalDateTime.now()
                            .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
                    Phrase footer = new Phrase(
                            "Documento generado el " + fechaHora + " · Sistema ServiSocial - Universidad Mariana",
                            FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(150, 150, 150)));
                    ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, footer,
                            (doc.left() + doc.right()) / 2, doc.bottom() - 10, 0);
                }
            });

            document.open();

            Color colorPrimario  = new Color(88, 28, 135);
            Color colorSecundario = new Color(147, 51, 234);
            Color colorTexto     = new Color(30, 41, 59);
            Color colorGris      = new Color(100, 116, 139);
            Color colorFondo     = new Color(250, 245, 255);

            try {
                Image logo = Image.getInstance(
                        "C:/Users/Marian Pabon/OneDrive/Desktop/servicio-social-microfrontend/public/full-logo.png");
                logo.scaleToFit(160, 70);
                logo.setAlignment(Element.ALIGN_CENTER);
                logo.setSpacingAfter(10f);
                document.add(logo);
            } catch (Exception ignored) {
            }

            addParrafo(document, "CERTIFICADO DE CUMPLIMIENTO",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, colorPrimario),
                    Element.ALIGN_CENTER, 4f, 2f);

            addParrafo(document, "Servicio Social Estudiantil — Universidad Mariana",
                    FontFactory.getFont(FontFactory.HELVETICA, 12, colorSecundario),
                    Element.ALIGN_CENTER, 0f, 20f);

            addSeparador(document, colorPrimario);

            Entidad entSsObj  = resolverEntidadSs(estudiante);
            Entidad entEduObj = estudiante.getEntidadEducativa();

            String nombreCompleto = estudiante.getNombres() + " " + estudiante.getApellidos();
            String tipoId  = estudiante.getTipoIdentificacion() != null
                    ? estudiante.getTipoIdentificacion().getTipo() : "Identificación";
            String entSS   = entSsObj != null
                    ? entSsObj.getNombre() : "No registrada";
            String entEdu  = entEduObj != null
                    ? entEduObj.getNombre() : "Universidad Mariana";
            String grado   = estudiante.getGrado() != null
                    ? estudiante.getGrado().getNombre() : "No especificado";

            String representanteSs = obtenerNombreRepresentanteSs(entSsObj);
            String coordinadorEdu  = obtenerNombreCoordinadorEdu(entEduObj, generadoPor);

            addParrafo(document,
                    "La Universidad Mariana, a través de su sistema de gestión ServiSocial, certifica que el(la) estudiante:",
                    FontFactory.getFont(FontFactory.HELVETICA, 12, colorTexto),
                    Element.ALIGN_JUSTIFIED, 10f, 6f);

            addParrafo(document, nombreCompleto,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, colorPrimario),
                    Element.ALIGN_CENTER, 0f, 6f);

            addParrafo(document, tipoId + ": " + estudiante.getIdentificacion(),
                    FontFactory.getFont(FontFactory.HELVETICA, 12, colorGris),
                    Element.ALIGN_CENTER, 0f, 16f);

            addParrafo(document,
                    "ha cumplido satisfactoriamente con la totalidad de las horas requeridas " +
                    "de Servicio Social Estudiantil, de acuerdo con los lineamientos " +
                    "institucionales vigentes.",
                    FontFactory.getFont(FontFactory.HELVETICA, 12, colorTexto),
                    Element.ALIGN_JUSTIFIED, 0f, 16f);

            PdfPTable tabla = new PdfPTable(new float[]{2.5f, 4f});
            tabla.setWidthPercentage(80f);
            tabla.setHorizontalAlignment(Element.ALIGN_CENTER);
            tabla.setSpacingBefore(10f);
            tabla.setSpacingAfter(20f);

            agregarFilaTabla(tabla, "Entidad de Servicio Social", entSS, colorFondo, colorTexto, colorPrimario);
            agregarFilaTabla(tabla, "Institución Educativa",     entEdu, Color.WHITE, colorTexto, colorPrimario);
            agregarFilaTabla(tabla, "Grado / Programa",          grado,  colorFondo, colorTexto, colorPrimario);
            agregarFilaTabla(tabla, "Horas Validadas",
                    (int) estado.horasValidadas() + " de " + (int) estado.horasRequeridas() + " horas",
                    Color.WHITE, colorTexto, colorPrimario);
            agregarFilaTabla(tabla, "Fecha de Certificación",
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy",
                            new java.util.Locale("es", "CO"))),
                    colorFondo, colorTexto, colorPrimario);

            document.add(tabla);

            addSeparador(document, colorPrimario);

            addParrafo(document, "Firmas Digitales de Certificación",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, colorPrimario),
                    Element.ALIGN_CENTER, 16f, 10f);

            PdfPTable firmas = new PdfPTable(2);
            firmas.setWidthPercentage(90f);
            firmas.setSpacingAfter(10f);

            agregarBloqueGrafico(firmas,
                    "Firma Digital — Entidad de Servicio Social",
                    representanteSs != null ? representanteSs : "Representante de la Entidad",
                    "Responsable del programa de Servicio Social",
                    entSS,
                    colorPrimario, colorFondo);

            agregarBloqueGrafico(firmas,
                    "Firma Digital — Institución Educativa",
                    coordinadorEdu != null ? coordinadorEdu : "Coordinación Institucional",
                    "Coordinador(a) de Servicio Social",
                    entEdu,
                    colorSecundario, new Color(240, 253, 250));

            document.add(firmas);

            addSeparador(document, new Color(203, 213, 225));

            addParrafo(document,
                    "Este documento ha sido generado electrónicamente por el Sistema ServiSocial " +
                    "y tiene plena validez institucional. Generado por: " + generadoPor,
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, colorGris),
                    Element.ALIGN_CENTER, 8f, 0f);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("[Certificado] Error al generar PDF del certificado", e);
            throw new RuntimeException("Error al generar el certificado PDF: " + e.getMessage(), e);
        }
    }

    private Entidad resolverEntidadSs(Usuario estudiante) {
        if (estudiante.getEntidadSs() != null) {
            return estudiante.getEntidadSs();
        }
        List<PostulacionEstudiante> postulaciones = postulacionRepository
                .findByEstudianteId(estudiante.getId());
        for (PostulacionEstudiante p : postulaciones) {
            if (Boolean.TRUE.equals(p.getEstado()) && p.getOfertaEntidad() != null && p.getOfertaEntidad().getEntidad() != null) {
                return p.getOfertaEntidad().getEntidad();
            }
        }
        for (PostulacionEstudiante p : postulaciones) {
            if (p.getOfertaEntidad() != null && p.getOfertaEntidad().getEntidad() != null) {
                return p.getOfertaEntidad().getEntidad();
            }
        }
        return null;
    }

    private String obtenerNombreRepresentanteSs(Entidad entidadSs) {
        if (entidadSs == null) {
            return null;
        }
        if (entidadSs.getRepresentanteLegal() != null && !entidadSs.getRepresentanteLegal().isBlank()) {
            return entidadSs.getRepresentanteLegal().trim();
        }
        List<Usuario> usuarios = usuarioRepository.findByEntidadSs_Id(entidadSs.getId());
        for (Usuario u : usuarios) {
            if (Boolean.TRUE.equals(u.getActivo())) {
                String nom = ((u.getNombres() != null ? u.getNombres() : "") + " " + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
                if (!nom.isBlank()) {
                    return nom;
                }
            }
        }
        List<Convenio> convenios = convenioRepository.findByEntidadSs_Id(entidadSs.getId());
        for (Convenio c : convenios) {
            if (c.getResponsable() != null && !c.getResponsable().isBlank()) {
                return c.getResponsable().trim();
            }
        }
        return null;
    }

    private String obtenerNombreCoordinadorEdu(Entidad entidadEdu, String generadoPor) {
        if (entidadEdu != null) {
            List<Usuario> usuarios = usuarioRepository.findByEntidadEducativa_Id(entidadEdu.getId());
            for (Usuario u : usuarios) {
                if (Boolean.TRUE.equals(u.getActivo()) && u.getGrado() == null && u.getEntidadSs() == null) {
                    String nom = ((u.getNombres() != null ? u.getNombres() : "") + " " + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
                    if (!nom.isBlank()) {
                        return nom;
                    }
                }
            }
            if (entidadEdu.getRepresentanteLegal() != null && !entidadEdu.getRepresentanteLegal().isBlank()) {
                return entidadEdu.getRepresentanteLegal().trim();
            }
        }
        if (generadoPor != null && !generadoPor.isBlank()) {
            Usuario user = usuarioRepository.findByCorreo(generadoPor)
                    .or(() -> usuarioRepository.findByCorreoIgnoreCase(generadoPor))
                    .orElse(null);
            if (user != null && user.getGrado() == null) {
                String nom = ((user.getNombres() != null ? user.getNombres() : "") + " " + (user.getApellidos() != null ? user.getApellidos() : "")).trim();
                if (!nom.isBlank()) {
                    return nom;
                }
            }
        }
        List<Usuario> todosActivos = usuarioRepository.findByActivo(true);
        for (Usuario u : todosActivos) {
            if (u.getEntidadEducativa() != null && u.getGrado() == null && u.getEntidadSs() == null) {
                String nom = ((u.getNombres() != null ? u.getNombres() : "") + " " + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
                if (!nom.isBlank()) {
                    return nom;
                }
            }
        }
        return null;
    }

    private void addParrafo(Document doc, String texto, Font font, int alignment,
                             float spacingBefore, float spacingAfter) throws DocumentException {
        Paragraph p = new Paragraph(texto, font);
        p.setAlignment(alignment);
        p.setSpacingBefore(spacingBefore);
        p.setSpacingAfter(spacingAfter);
        doc.add(p);
    }

    private void addSeparador(Document doc, Color color) throws DocumentException {
        PdfPTable sep = new PdfPTable(1);
        sep.setWidthPercentage(100f);
        sep.setSpacingBefore(6f);
        sep.setSpacingAfter(6f);
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(color);
        cell.setFixedHeight(2f);
        cell.setBorder(Rectangle.NO_BORDER);
        sep.addCell(cell);
        doc.add(sep);
    }

    private void agregarFilaTabla(PdfPTable tabla, String etiqueta, String valor,
                                   Color bgColor, Color textColor, Color labelColor) {
        Font fLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, labelColor);
        Font fValue = FontFactory.getFont(FontFactory.HELVETICA, 10, textColor);

        PdfPCell cLabel = new PdfPCell(new Phrase(etiqueta, fLabel));
        cLabel.setBackgroundColor(bgColor);
        cLabel.setPadding(7f);
        cLabel.setBorderColor(new Color(221, 214, 254));
        tabla.addCell(cLabel);

        PdfPCell cValue = new PdfPCell(new Phrase(valor, fValue));
        cValue.setBackgroundColor(bgColor);
        cValue.setPadding(7f);
        cValue.setBorderColor(new Color(221, 214, 254));
        tabla.addCell(cValue);
    }

    private void agregarBloqueGrafico(PdfPTable tabla, String titulo, String nombrePersona,
                                       String cargo, String entidad, Color colorTitulo, Color bgColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bgColor);
        cell.setPadding(12f);
        cell.setBorderColor(new Color(221, 214, 254));
        cell.setBorderWidth(0.8f);

        Paragraph p = new Paragraph();
        p.add(new Chunk(titulo + "\n\n",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, colorTitulo)));

        if (nombrePersona != null && !nombrePersona.isBlank()) {
            p.add(new Chunk(nombrePersona + "\n",
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, new Color(30, 41, 59))));
        }

        p.add(new Chunk("_________________________________\n",
                FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139))));
        
        if (cargo != null && !cargo.isBlank()) {
            p.add(new Chunk(cargo + "\n",
                    FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, new Color(71, 85, 105))));
        }

        if (entidad != null && !entidad.isBlank()) {
            p.add(new Chunk(entidad,
                    FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(100, 116, 139))));
        }

        p.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(p);
        tabla.addCell(cell);
    }
}
