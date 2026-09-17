package com.mgj.servicio_social.export;

import com.mgj.servicio_social.model.Auditoria;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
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
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Slf4j
@Component
public class AuditoriaPdfExporter implements AuditoriaExporter {

    @Override
    public byte[] export(List<Auditoria> data) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            PdfWriter writer = PdfWriter.getInstance(document, out);

            final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

            writer.setPageEvent(new PdfPageEventHelper() {
                @Override
                public void onEndPage(PdfWriter w, Document doc) {
                    PdfContentByte cb = w.getDirectContent();
                    String fechaHora = LocalDateTime.now().format(dtf);
                    Phrase footer = new Phrase(
                            "Reporte de Auditoría — ServiSocial · Generado el " + fechaHora +
                                    "  |  Pág. " + w.getPageNumber(),
                            FontFactory.getFont(FontFactory.HELVETICA, 8, new Color(150, 150, 150)));
                    ColumnText.showTextAligned(cb, Element.ALIGN_CENTER, footer,
                            (doc.left() + doc.right()) / 2, doc.bottom() - 10, 0);
                }
            });

            document.open();

            Color colorPrimario = new Color(88, 28, 135);
            Color colorHeaderBg = new Color(243, 232, 255);
            Color colorBorderHdr = new Color(216, 180, 254);
            Color colorBorder = new Color(229, 231, 235);
            Color colorTexto = new Color(30, 41, 59);
            Color colorGris = new Color(100, 116, 139);

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, colorPrimario);
            Paragraph titulo = new Paragraph("Reporte de Auditoría del Sistema", titleFont);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(4f);
            document.add(titulo);

            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, colorGris);
            Paragraph subtitulo = new Paragraph(
                    "Generado el "
                            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy HH:mm",
                                    new Locale("es", "CO")))
                            +
                            " | Total de registros: " + data.size(),
                    subtitleFont);
            subtitulo.setAlignment(Element.ALIGN_CENTER);
            subtitulo.setSpacingAfter(16f);
            document.add(subtitulo);

            PdfPTable sep = new PdfPTable(1);
            sep.setWidthPercentage(100f);
            sep.setSpacingAfter(12f);
            PdfPCell sepCell = new PdfPCell();
            sepCell.setBackgroundColor(colorPrimario);
            sepCell.setFixedHeight(2f);
            sepCell.setBorder(Rectangle.NO_BORDER);
            sep.addCell(sepCell);
            document.add(sep);

            PdfPTable tabla = new PdfPTable(new float[] { 3.5f, 2f, 2f, 5f, 2.5f });
            tabla.setWidthPercentage(100f);

            String[] encabezados = { "ID Registro", "ID Usuario", "Tipo de Cambio", "Descripción del Cambio",
                    "Fecha / Hora" };
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, colorPrimario);
            for (String h : encabezados) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setBackgroundColor(colorHeaderBg);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cell.setPadding(8f);
                cell.setBorderWidth(0.5f);
                cell.setBorderColor(colorBorderHdr);
                tabla.addCell(cell);
            }

            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 8, colorTexto);
            boolean alternate = false;

            for (Auditoria a : data) {
                Color rowBg = alternate ? new Color(249, 250, 251) : Color.WHITE;
                String[] valores = {
                        a.getId() != null ? a.getId().toString().substring(0, 8) + "..." : "N/A",
                        a.getIdUsuario() != null ? a.getIdUsuario().toString().substring(0, 8) + "..." : "N/A",
                        a.getTipoCambio() != null ? a.getTipoCambio() : "N/A",
                        a.getCambio() != null ? a.getCambio() : "N/A",
                        a.getFecha() != null ? a.getFecha().format(dtf) : "N/A"
                };
                for (String val : valores) {
                    PdfPCell c = new PdfPCell(new Phrase(val, cellFont));
                    c.setBackgroundColor(rowBg);
                    c.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    c.setPadding(5f);
                    c.setBorderWidth(0.5f);
                    c.setBorderColor(colorBorder);
                    tabla.addCell(c);
                }
                alternate = !alternate;
            }

            document.add(tabla);

            String hashContenido = calcularHashIntegridad(data);
            document.add(Chunk.NEWLINE);
            Font hashFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 7, colorGris);
            Paragraph hashP = new Paragraph("Hash de integridad SHA-256: " + hashContenido, hashFont);
            hashP.setAlignment(Element.ALIGN_CENTER);
            hashP.setSpacingBefore(12f);
            document.add(hashP);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            log.error("[AUDITORIA] Error al generar PDF", e);
            throw new RuntimeException("Error al generar el reporte PDF de auditoría: " + e.getMessage(), e);
        }
    }

    private String calcularHashIntegridad(List<Auditoria> datos) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Auditoria a : datos) {
                sb.append(a.getId()).append(a.getIdUsuario())
                        .append(a.getTipoCambio()).append(a.getCambio()).append(a.getFecha());
            }
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return "hash-no-disponible";
        }
    }
}
