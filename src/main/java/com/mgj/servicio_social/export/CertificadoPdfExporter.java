package com.mgj.servicio_social.export;

import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Usuario;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Component
public class CertificadoPdfExporter {

    private static final String LOGO_PATH = "C:/Users/Marian Pabon/OneDrive/Desktop/servicio-social-microfrontend/public/full-logo.png";
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter DATE_SPANISH_FORMATTER = DateTimeFormatter.ofPattern(
            "dd 'de' MMMM 'de' yyyy", Locale.of("es", "CO"));

    private static final Color COLOR_PRIMARIO = new Color(88, 28, 135);
    private static final Color COLOR_SECUNDARIO = new Color(147, 51, 234);
    private static final Color COLOR_TEXTO = new Color(30, 41, 59);
    private static final Color COLOR_GRIS = new Color(100, 116, 139);
    private static final Color COLOR_FONDO = new Color(250, 245, 255);
    private static final Color COLOR_BORDER = new Color(221, 214, 254);
    private static final Color COLOR_TEAL_BG = new Color(240, 253, 250);
    private static final Color COLOR_DIVIDER = new Color(203, 213, 225);

    public byte[] export(Usuario estudiante, CertificadoEstadoDTO estado, Entidad entSsObj,
                         String representanteSs, String coordinadorEdu, String generadoPor) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            setupWriter(document, out);
            document.open();

            addLogo(document);
            addHeaderTitles(document);

            Entidad entEduObj = estudiante.getEntidadEducativa();
            String entSS = entSsObj != null ? entSsObj.getNombre() : "No registrada";
            String entEdu = entEduObj != null ? entEduObj.getNombre() : "Universidad Mariana";

            addStudentInfo(document, estudiante);
            addDataTable(document, estudiante, estado, entSS, entEdu);
            addSignatures(document, entSS, entEdu, representanteSs, coordinadorEdu);
            addFooterNotice(document, generadoPor);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("[Certificado] Error al generar PDF del certificado", e);
            throw new RuntimeException("Error al generar el certificado PDF: " + e.getMessage(), e);
        }
    }

    private void setupWriter(Document document, ByteArrayOutputStream out) {
        PdfWriter writer = PdfWriter.getInstance(document, out);
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document doc) {
                PdfContentByte cb = w.getDirectContent();
                String fechaHora = LocalDateTime.now().format(DATE_TIME_FORMATTER);
                Phrase footer = new Phrase(
                        "Documento generado el " + fechaHora + " · Sistema ServiSocial - Universidad Mariana",
                        FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(150, 150, 150)));
                ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, footer,
                        (doc.left() + doc.right()) / 2, doc.bottom() - 10, 0);
            }
        });
    }

    private void addLogo(Document document) {
        try {
            Image logo = Image.getInstance(LOGO_PATH);
            logo.scaleToFit(160, 70);
            logo.setAlignment(Element.ALIGN_CENTER);
            logo.setSpacingAfter(10f);
            document.add(logo);
        } catch (Exception ignored) {
        }
    }

    private void addHeaderTitles(Document document) throws DocumentException {
        addParrafo(document, "CERTIFICADO DE CUMPLIMIENTO",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, COLOR_PRIMARIO),
                Element.ALIGN_CENTER, 4f, 2f);

        addParrafo(document, "Servicio Social Estudiantil — Universidad Mariana",
                FontFactory.getFont(FontFactory.HELVETICA, 12, COLOR_SECUNDARIO),
                Element.ALIGN_CENTER, 0f, 20f);

        addSeparador(document, COLOR_PRIMARIO);
    }

    private void addStudentInfo(Document document, Usuario estudiante) throws DocumentException {
        String nombreCompleto = estudiante.getNombres() + " " + estudiante.getApellidos();
        String tipoId = estudiante.getTipoIdentificacion() != null
                ? estudiante.getTipoIdentificacion().getTipo() : "Identificación";

        addParrafo(document,
                "La Universidad Mariana, a través de su sistema de gestión ServiSocial, certifica que el(la) estudiante:",
                FontFactory.getFont(FontFactory.HELVETICA, 12, COLOR_TEXTO),
                Element.ALIGN_JUSTIFIED, 10f, 6f);

        addParrafo(document, nombreCompleto,
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, COLOR_PRIMARIO),
                Element.ALIGN_CENTER, 0f, 6f);

        addParrafo(document, tipoId + ": " + estudiante.getIdentificacion(),
                FontFactory.getFont(FontFactory.HELVETICA, 12, COLOR_GRIS),
                Element.ALIGN_CENTER, 0f, 16f);

        addParrafo(document,
                "ha cumplido satisfactoriamente con la totalidad de las horas requeridas " +
                "de Servicio Social Estudiantil, de acuerdo con los lineamientos " +
                "institucionales vigentes.",
                FontFactory.getFont(FontFactory.HELVETICA, 12, COLOR_TEXTO),
                Element.ALIGN_JUSTIFIED, 0f, 16f);
    }

    private void addDataTable(Document document, Usuario estudiante, CertificadoEstadoDTO estado,
                             String entSS, String entEdu) throws DocumentException {
        String grado = estudiante.getGrado() != null
                ? estudiante.getGrado().getNombre() : "No especificado";

        PdfPTable tabla = new PdfPTable(new float[]{2.5f, 4f});
        tabla.setWidthPercentage(80f);
        tabla.setHorizontalAlignment(Element.ALIGN_CENTER);
        tabla.setSpacingBefore(10f);
        tabla.setSpacingAfter(20f);

        agregarFilaTabla(tabla, "Entidad de Servicio Social", entSS, COLOR_FONDO, COLOR_TEXTO, COLOR_PRIMARIO);
        agregarFilaTabla(tabla, "Institución Educativa", entEdu, Color.WHITE, COLOR_TEXTO, COLOR_PRIMARIO);
        agregarFilaTabla(tabla, "Grado / Programa", grado, COLOR_FONDO, COLOR_TEXTO, COLOR_PRIMARIO);
        agregarFilaTabla(tabla, "Horas Validadas",
                (int) estado.horasValidadas() + " de " + (int) estado.horasRequeridas() + " horas",
                Color.WHITE, COLOR_TEXTO, COLOR_PRIMARIO);
        agregarFilaTabla(tabla, "Fecha de Certificación",
                LocalDateTime.now().format(DATE_SPANISH_FORMATTER),
                COLOR_FONDO, COLOR_TEXTO, COLOR_PRIMARIO);

        document.add(tabla);
    }

    private void addSignatures(Document document, String entSS, String entEdu,
                              String representanteSs, String coordinadorEdu) throws DocumentException {
        addSeparador(document, COLOR_PRIMARIO);

        addParrafo(document, "Firmas Digitales de Certificación",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, COLOR_PRIMARIO),
                Element.ALIGN_CENTER, 16f, 10f);

        PdfPTable firmas = new PdfPTable(2);
        firmas.setWidthPercentage(90f);
        firmas.setSpacingAfter(10f);

        agregarBloqueGrafico(firmas,
                "Firma Digital — Entidad de Servicio Social",
                representanteSs != null ? representanteSs : "Representante de la Entidad",
                "Responsable del programa de Servicio Social",
                entSS,
                COLOR_PRIMARIO, COLOR_FONDO);

        agregarBloqueGrafico(firmas,
                "Firma Digital — Institución Educativa",
                coordinadorEdu != null ? coordinadorEdu : "Coordinación Institucional",
                "Coordinador(a) de Servicio Social",
                entEdu,
                COLOR_SECUNDARIO, COLOR_TEAL_BG);

        document.add(firmas);
    }

    private void addFooterNotice(Document document, String generadoPor) throws DocumentException {
        addSeparador(document, COLOR_DIVIDER);

        addParrafo(document,
                "Este documento ha sido generado electrónicamente por el Sistema ServiSocial " +
                "y tiene plena validez institucional. Generado por: " + generadoPor,
                FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 9, COLOR_GRIS),
                Element.ALIGN_CENTER, 8f, 0f);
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
        cLabel.setBorderColor(COLOR_BORDER);
        tabla.addCell(cLabel);

        PdfPCell cValue = new PdfPCell(new Phrase(valor, fValue));
        cValue.setBackgroundColor(bgColor);
        cValue.setPadding(7f);
        cValue.setBorderColor(COLOR_BORDER);
        tabla.addCell(cValue);
    }

    private void agregarBloqueGrafico(PdfPTable tabla, String titulo, String nombrePersona,
                                      String cargo, String entidad, Color colorTitulo, Color bgColor) {
        PdfPCell cell = new PdfPCell();
        cell.setBackgroundColor(bgColor);
        cell.setPadding(12f);
        cell.setBorderColor(COLOR_BORDER);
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
