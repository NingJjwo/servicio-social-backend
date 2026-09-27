package com.mgj.servicio_social.export;

import com.mgj.servicio_social.dto.certificado.CertificadoEstadoDTO;
import com.mgj.servicio_social.model.Entidad;
import com.mgj.servicio_social.model.Usuario;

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
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Slf4j
@Component
public class CertificadoPdfExporter {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final DateTimeFormatter YEAR_FORMATTER = DateTimeFormatter.ofPattern("yyyy");

    private static final Color COLOR_HEADER = new Color(50, 50, 50);
    private static final Color COLOR_CERTIFICA = new Color(40, 40, 40);
    private static final Color COLOR_NOMBRE = new Color(30, 41, 59);
    private static final Color COLOR_CUERPO = new Color(70, 70, 70);
    private static final Color COLOR_GRIS_CLARO = new Color(130, 130, 130);

    public byte[] export(Usuario estudiante, CertificadoEstadoDTO estado, Entidad entSsObj, String nombrePlaza,
                         String representanteSs, String coordinadorEdu, String generadoPor) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            // Horizontal layout A4 landscape
            Document document = new Document(PageSize.A4.rotate(), 40f, 40f, 25f, 25f);
            setupWriter(document, out);
            document.open();

            String entSS = entSsObj != null ? entSsObj.getNombre() : "ENTIDAD DE SERVICIO SOCIAL";
            Entidad entEduObj = estudiante.getEntidadEducativa();
            String entEdu = entEduObj != null ? entEduObj.getNombre() : "INSTITUCIÓN EDUCATIVA";

            addHeaderLogos(document, entSsObj);
            addHeaderTitle(document, entSS, nombrePlaza);
            addCertificaTitle(document);
            addStudentName(document, estudiante);
            addCertificationBody(document, estudiante, estado, entSS, entEdu, nombrePlaza);
            addFooterNotice(document, entSsObj);
            addSignatures(document, entSS, entEdu, representanteSs, coordinadorEdu);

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
                        "Certificado Oficial - Documento digital generado el " + fechaHora + " · Sistema ServiSocial",
                        FontFactory.getFont(FontFactory.HELVETICA, 8, COLOR_GRIS_CLARO));
                ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, footer,
                        (doc.left() + doc.right()) / 2, doc.bottom() - 12, 0);
            }
        });
    }

    private void addHeaderLogos(Document document, Entidad entSsObj) throws DocumentException {
        PdfPTable table = new PdfPTable(new float[]{1f, 2f, 1f});
        table.setWidthPercentage(100f);
        table.setSpacingAfter(10f);

        // 1. Escudo de Colombia (Superior Izquierda)
        PdfPCell leftCell = new PdfPCell();
        leftCell.setBorder(Rectangle.NO_BORDER);
        leftCell.setHorizontalAlignment(Element.ALIGN_LEFT);
        leftCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Image escColombia = cargarImagenClasspath("images/escudo_colombia.png");
        if (escColombia != null) {
            escColombia.scaleToFit(65, 65);
            leftCell.addElement(escColombia);
        }

        // 2. Escudo / Imagen de la Entidad (Centro)
        PdfPCell centerCell = new PdfPCell();
        centerCell.setBorder(Rectangle.NO_BORDER);
        centerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        centerCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Image imgEntidad = cargarImagenEntidad(entSsObj != null ? entSsObj.getImage() : null);
        if (imgEntidad != null) {
            imgEntidad.scaleToFit(110, 60);
            imgEntidad.setAlignment(Element.ALIGN_CENTER);
            centerCell.addElement(imgEntidad);
        }

        // 3. Logo Servisocial (Superior Derecha)
        PdfPCell rightCell = new PdfPCell();
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        rightCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        Image imgServisocial = cargarImagenClasspath("images/servisocial_logo.png");
        if (imgServisocial != null) {
            imgServisocial.scaleToFit(120, 55);
            imgServisocial.setAlignment(Element.ALIGN_RIGHT);
            rightCell.addElement(imgServisocial);
        }

        table.addCell(leftCell);
        table.addCell(centerCell);
        table.addCell(rightCell);
        document.add(table);
    }

    private void addHeaderTitle(Document document, String entSS, String nombrePlaza) throws DocumentException {
        String anio = LocalDate.now().format(YEAR_FORMATTER);

        addParrafo(document, entSS.toUpperCase(Locale.ROOT),
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, COLOR_HEADER),
                Element.ALIGN_CENTER, 0f, 2f);

        if (nombrePlaza != null && !nombrePlaza.isBlank()) {
            String textoPlaza = nombrePlaza.toLowerCase(Locale.ROOT).startsWith("programa") ? nombrePlaza : "Programa " + nombrePlaza;
            addParrafo(document, textoPlaza,
                    FontFactory.getFont(FontFactory.HELVETICA, 11, COLOR_CUERPO),
                    Element.ALIGN_CENTER, 0f, 2f);
        }

        addParrafo(document, "Servicio Social Estudiantil Obligatorio " + anio,
                FontFactory.getFont(FontFactory.HELVETICA, 11, COLOR_CUERPO),
                Element.ALIGN_CENTER, 0f, 15f);
    }

    private void addCertificaTitle(Document document) throws DocumentException {
        addParrafo(document, "C E R T I F I C A",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, COLOR_CERTIFICA),
                Element.ALIGN_CENTER, 0f, 12f);
    }

    private void addStudentName(Document document, Usuario estudiante) throws DocumentException {
        String nombreCompleto = estudiante.nombreCompleto();

        addParrafo(document, nombreCompleto,
                FontFactory.getFont(FontFactory.HELVETICA_BOLDOBLIQUE, 22, COLOR_NOMBRE),
                Element.ALIGN_CENTER, 0f, 14f);
    }

    private void addCertificationBody(Document document, Usuario estudiante, CertificadoEstadoDTO estado,
                                       String entSS, String entEdu, String nombrePlaza) throws DocumentException {
        int horasTotales = (int) estado.horasRequeridas();
        String anio = LocalDate.now().format(YEAR_FORMATTER);

        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setLeading(18f);
        p.setSpacingBefore(0f);
        p.setSpacingAfter(14f);

        Font fontNormal = FontFactory.getFont(FontFactory.HELVETICA, 11, COLOR_CUERPO);
        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, COLOR_CUERPO);

        String plazaTexto = (nombrePlaza != null && !nombrePlaza.isBlank()) ? nombrePlaza : "Servicio Social Estudiantil";

        p.add(new Phrase("Realizó las actividades planeadas según programa: ", fontNormal));
        p.add(new Phrase(plazaTexto, fontBold));
        p.add(new Phrase(", con validez para la aprobación de un total de ", fontNormal));
        p.add(new Phrase(horasTotales + " horas", fontBold));
        p.add(new Phrase(", de conformidad con la ley 115 de 1994, realizado en la ", fontNormal));
        p.add(new Phrase(entSS.toUpperCase(Locale.ROOT), fontBold));
        p.add(new Phrase(" en convenio con la ", fontNormal));
        p.add(new Phrase(entEdu.toUpperCase(Locale.ROOT), fontBold));
        p.add(new Phrase(", durante el año lectivo " + anio + ".", fontNormal));

        document.add(p);
    }

    private void addFooterNotice(Document document, Entidad entSsObj) throws DocumentException {
        LocalDate hoy = LocalDate.now();
        String anio = hoy.format(YEAR_FORMATTER);

        String municipio = (entSsObj != null && entSsObj.getMunicipio() != null)
                ? entSsObj.getMunicipio().getNombre()
                : "Cartagena de Indias";

        String fechaExpedicionStr = "Se expide en " + municipio + " a los " + hoy.getDayOfMonth()
                + " días del mes de " + obtenerMesEspanol(hoy.getMonthValue()) + " del año " + anio + ".";

        addParrafo(document, "El programa fue registrado en el Comité de Profesores Coordinadores del Servicio S.S.E.O. de la institución.",
                FontFactory.getFont(FontFactory.HELVETICA, 9.5f, COLOR_GRIS_CLARO),
                Element.ALIGN_CENTER, 0f, 3f);

        addParrafo(document, fechaExpedicionStr,
                FontFactory.getFont(FontFactory.HELVETICA, 9.5f, COLOR_GRIS_CLARO),
                Element.ALIGN_CENTER, 0f, 35f);
    }

    private void addSignatures(Document document, String entSS, String entEdu,
                              String representanteSs, String coordinadorEdu) throws DocumentException {
        PdfPTable firmas = new PdfPTable(2);
        firmas.setWidthPercentage(80f);
        firmas.setHorizontalAlignment(Element.ALIGN_CENTER);

        String repNombre = representanteSs != null && !representanteSs.isBlank() ? representanteSs : "Encargado de la Entidad";
        String coordNombre = coordinadorEdu != null && !coordinadorEdu.isBlank() ? coordinadorEdu : "Coordinador(a) S.S.E.O.";

        agregarFirmaColumna(firmas, repNombre, "Encargado de la Entidad");
        agregarFirmaColumna(firmas, coordNombre, "Coordinador(a) S.S.E.O.");

        document.add(firmas);
    }

    private void agregarFirmaColumna(PdfPTable tabla, String nombre, String cargo) {
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setVerticalAlignment(Element.ALIGN_BOTTOM);

        Paragraph p = new Paragraph();
        p.setAlignment(Element.ALIGN_CENTER);
        p.setLeading(14f);

        if (nombre != null && !nombre.isBlank()) {
            p.add(new Phrase(nombre + "\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, COLOR_NOMBRE)));
        } else {
            p.add(new Phrase("\n", FontFactory.getFont(FontFactory.HELVETICA, 10)));
        }

        p.add(new Phrase("___________________________\n", FontFactory.getFont(FontFactory.HELVETICA, 9, COLOR_GRIS_CLARO)));
        p.add(new Phrase(cargo, FontFactory.getFont(FontFactory.HELVETICA, 9, COLOR_CUERPO)));

        cell.addElement(p);
        tabla.addCell(cell);
    }

    private void addParrafo(Document doc, String texto, Font font, int alignment,
                            float spacingBefore, float spacingAfter) throws DocumentException {
        Paragraph p = new Paragraph(texto, font);
        p.setAlignment(alignment);
        p.setSpacingBefore(spacingBefore);
        p.setSpacingAfter(spacingAfter);
        doc.add(p);
    }

    private Image cargarImagenClasspath(String path) {
        try {
            ClassPathResource res = new ClassPathResource(path);
            if (res.exists()) {
                return Image.getInstance(res.getURL());
            }
        } catch (Exception e) {
            log.warn("[Certificado] No se pudo cargar imagen desde classpath path='{}': {}", path, e.getMessage());
        }
        return null;
    }

    private Image cargarImagenEntidad(String pathOrUrl) {
        if (pathOrUrl == null || pathOrUrl.isBlank()) return null;
        try {
            if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
                return Image.getInstance(pathOrUrl);
            }
            String cleanName = pathOrUrl.replace("/api/images/", "").replace("\\", "/");
            if (cleanName.startsWith("/")) {
                cleanName = cleanName.substring(1);
            }

            File fileDirect = new File(pathOrUrl);
            if (fileDirect.exists()) {
                return Image.getInstance(fileDirect.getAbsolutePath());
            }

            File fileUploadsImages = new File("./uploads/images/" + cleanName);
            if (fileUploadsImages.exists()) {
                return Image.getInstance(fileUploadsImages.getAbsolutePath());
            }

            File fileUploads = new File("./uploads/" + cleanName);
            if (fileUploads.exists()) {
                return Image.getInstance(fileUploads.getAbsolutePath());
            }

            File fileDocs = new File("./uploads/documentos/" + cleanName);
            if (fileDocs.exists()) {
                return Image.getInstance(fileDocs.getAbsolutePath());
            }
        } catch (Exception e) {
            log.warn("[Certificado] No se pudo cargar logo de la entidad desde: {}", pathOrUrl, e.getMessage());
        }
        return null;
    }

    private String obtenerMesEspanol(int mes) {
        String[] meses = {"enero", "febrero", "marzo", "abril", "mayo", "junio",
                "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"};
        if (mes >= 1 && mes <= 12) {
            return meses[mes - 1];
        }
        return "noviembre";
    }
}
