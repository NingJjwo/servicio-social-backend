package com.mgj.servicio_social.export;

import com.mgj.servicio_social.model.VistaSeguimientoEstudiante;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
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
import java.util.List;
import java.util.Locale;

@Slf4j
@Component
public class DashboardPdfExporter {

    private static final String LOGO_PATH = "C:/Users/Marian Pabon/OneDrive/Desktop/servicio-social-microfrontend/public/full-logo.png";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private static final Color COLOR_TITLE = new Color(30, 41, 59);
    private static final Color COLOR_HEADER_TEXT = new Color(107, 33, 168);
    private static final Color COLOR_HEADER_BG = new Color(243, 232, 255);
    private static final Color COLOR_HEADER_BORDER = new Color(216, 180, 254);
    private static final Color COLOR_CELL_TEXT = new Color(55, 65, 81);
    private static final Color COLOR_CELL_BORDER = new Color(229, 231, 235);
    private static final Color COLOR_ROW_ALT = new Color(249, 250, 251);
    private static final Color COLOR_FOOTER = new Color(150, 150, 150);

    private static final float[] COLUMN_WIDTHS = {1.5f, 3f, 2f, 3f, 1f, 1f, 1f, 2f};
    private static final String[] HEADERS = {"Identificación", "Nombre", "Grado", "Entidad", "H. Val", "H. Tot", "%", "Estado"};

    public byte[] export(List<VistaSeguimientoEstudiante> data) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            setupWriter(document, out);
            document.open();

            addLogo(document);
            addTitle(document);
            addTable(document, data);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            log.error("[Dashboard] Error al generar PDF del reporte", e);
            throw new RuntimeException("Error inesperado al generar el PDF del reporte", e);
        }
    }

    private void setupWriter(Document document, ByteArrayOutputStream out) {
        PdfWriter writer = PdfWriter.getInstance(document, out);
        writer.setPageEvent(new PdfPageEventHelper() {
            @Override
            public void onEndPage(PdfWriter w, Document doc) {
                PdfContentByte cb = w.getDirectContent();
                String fecha = LocalDateTime.now().format(DATE_FORMATTER);
                Phrase footer = new Phrase("Exportado el: " + fecha, FontFactory.getFont(FontFactory.HELVETICA, 10, COLOR_FOOTER));
                ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT, footer, doc.right(), doc.bottom() - 10, 0);
            }
        });
    }

    private void addLogo(Document document) {
        try {
            Image img = Image.getInstance(LOGO_PATH);
            img.scaleToFit(180, 80);
            img.setAlignment(Element.ALIGN_CENTER);
            img.setSpacingAfter(15f);
            document.add(img);
        } catch (Exception ignored) {
        }
    }

    private void addTitle(Document document) throws DocumentException {
        Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, COLOR_TITLE);
        Paragraph p = new Paragraph("Reporte de Seguimiento Estudiantil", font);
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingAfter(20f);
        document.add(p);
    }

    private void addTable(Document document, List<VistaSeguimientoEstudiante> data) throws DocumentException {
        PdfPTable table = new PdfPTable(COLUMN_WIDTHS);
        table.setWidthPercentage(100f);

        addTableHeaders(table);
        addTableRows(table, data);

        document.add(table);
    }

    private void addTableHeaders(PdfPTable table) {
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, COLOR_HEADER_TEXT);
        for (String h : HEADERS) {
            PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            cell.setBackgroundColor(COLOR_HEADER_BG);
            cell.setPadding(8f);
            cell.setBorderWidth(0.5f);
            cell.setBorderColor(COLOR_HEADER_BORDER);
            table.addCell(cell);
        }
    }

    private void addTableRows(PdfPTable table, List<VistaSeguimientoEstudiante> data) {
        Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, COLOR_CELL_TEXT);
        boolean alternate = false;

        for (VistaSeguimientoEstudiante v : data) {
            Color rowBg = alternate ? COLOR_ROW_ALT : Color.WHITE;
            for (String val : extractRowValues(v)) {
                PdfPCell c = new PdfPCell(new Phrase(val != null ? val : "", cellFont));
                c.setBackgroundColor(rowBg);
                c.setHorizontalAlignment(Element.ALIGN_CENTER);
                c.setVerticalAlignment(Element.ALIGN_MIDDLE);
                c.setPadding(6f);
                c.setBorderWidth(0.5f);
                c.setBorderColor(COLOR_CELL_BORDER);
                table.addCell(c);
            }
            alternate = !alternate;
        }
    }

    private String[] extractRowValues(VistaSeguimientoEstudiante v) {
        double horasTotales = v.getHorasTotales() != null ? v.getHorasTotales() : 0.0;
        double horasValidadas = v.getHorasValidadas() != null ? v.getHorasValidadas() : 0.0;
        double porcentaje = horasTotales > 0 ? (horasValidadas * 100.0) / horasTotales : 0.0;

        return new String[] {
                v.getIdentificacion(),
                v.getNombreCompleto(),
                v.getGrado(),
                v.getEntidadNombre(),
                String.valueOf(horasValidadas),
                String.valueOf(horasTotales),
                String.format(Locale.US, "%.1f%%", porcentaje),
                v.getEstado()
        };
    }
}
