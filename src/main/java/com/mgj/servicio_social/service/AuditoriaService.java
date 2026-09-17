package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaFilterDTO;
import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaResponseDTO;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Auditoria;
import com.mgj.servicio_social.repository.AuditoriaRepository;
import com.mgj.servicio_social.util.SecurityUtils;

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
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    @Transactional
    public void registrar(UUID idUsuario, String tipoCambio, String cambio) {
        try {
            UUID uid = (idUsuario != null) ? idUsuario : UUID.fromString("00000000-0000-0000-0000-000000000000");
            String cambioTruncado = (cambio != null && cambio.length() > 255)
                    ? cambio.substring(0, 252) + "..."
                    : cambio;

            Auditoria auditoria = Auditoria.builder()
                    .idUsuario(uid)
                    .tipoCambio(tipoCambio)
                    .cambio(cambioTruncado)
                    .fecha(LocalDateTime.now())
                    .build();

            auditoriaRepository.save(auditoria);
            log.debug("[AUDITORIA] {} | usuario={} | {}", tipoCambio, uid, cambioTruncado);
        } catch (Exception e) {
            log.error("[AUDITORIA] Error al registrar auditoría: {}", e.getMessage(), e);
        }
    }

    @Transactional
    public void registrar(String tipoCambio, String cambio) {
        registrar(SecurityUtils.getCurrentUserId(), tipoCambio, cambio);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> findAll(Pageable pageable) {
        return auditoriaRepository.findAll(pageable).map(AuditoriaResponseDTO::from);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> findByFiltros(AuditoriaFilterDTO filtros, Pageable pageable) {
        return auditoriaRepository.findAll(buildSpec(filtros), pageable).map(AuditoriaResponseDTO::from);
    }

    @Transactional(readOnly = true)
    public List<AuditoriaResponseDTO> findByUsuario(UUID idUsuario) {
        return auditoriaRepository.findByIdUsuarioOrderByFechaDesc(idUsuario)
                .stream()
                .map(AuditoriaResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AuditoriaResponseDTO findById(UUID id) {
        return auditoriaRepository.findById(id)
                .map(AuditoriaResponseDTO::from)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de auditoría no encontrado con ID: " + id));
    }

    @Transactional
    public AuditoriaResponseDTO revertir(UUID auditoriaId) {
        Auditoria original = auditoriaRepository.findById(auditoriaId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Registro de auditoría no encontrado con ID: " + auditoriaId));

        UUID adminId = SecurityUtils.getCurrentUserId();
        String detalle = String.format("REVERSIÓN del registro [%s] | tipo=%s | cambio='%s'",
                auditoriaId, original.getTipoCambio(), original.getCambio());

        Auditoria reversion = Auditoria.builder()
                .idUsuario(adminId != null ? adminId : UUID.fromString("00000000-0000-0000-0000-000000000000"))
                .tipoCambio("REVERSION")
                .cambio(detalle.length() > 255 ? detalle.substring(0, 252) + "..." : detalle)
                .fecha(LocalDateTime.now())
                .build();

        auditoriaRepository.save(reversion);
        log.info("[AUDITORIA] Reversión registrada por admin={} sobre registro={}", adminId, auditoriaId);
        return AuditoriaResponseDTO.from(reversion);
    }

    @Transactional(readOnly = true)
    public byte[] exportarPdf(AuditoriaFilterDTO filtros) {
        List<Auditoria> datos = auditoriaRepository.findAll(
                buildSpec(filtros),
                Sort.by(Sort.Direction.DESC, "fecha"));
        return buildPdf(datos);
    }

    @Transactional(readOnly = true)
    public byte[] exportarExcel(AuditoriaFilterDTO filtros) throws IOException {
        List<Auditoria> datos = auditoriaRepository.findAll(
                buildSpec(filtros),
                Sort.by(Sort.Direction.DESC, "fecha"));
        return buildExcel(datos);
    }

    private byte[] buildPdf(List<Auditoria> datos) {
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
                            " | Total de registros: " + datos.size(),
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

            for (Auditoria a : datos) {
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

            String hashContenido = calcularHashIntegridad(datos);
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

    private byte[] buildExcel(List<Auditoria> datos) throws IOException {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Auditoría");

            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);
            XSSFFont headerFont = ((XSSFWorkbook) workbook).createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerFont.setFontHeightInPoints((short) 10);
            headerStyle.setFont(headerFont);

            CellStyle cellStyle = workbook.createCellStyle();
            cellStyle.setBorderBottom(BorderStyle.THIN);
            cellStyle.setBorderTop(BorderStyle.THIN);
            cellStyle.setBorderLeft(BorderStyle.THIN);
            cellStyle.setBorderRight(BorderStyle.THIN);
            cellStyle.setWrapText(true);

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("REPORTE DE AUDITORÍA DEL SISTEMA — ServiSocial");
            CellStyle titleStyle = workbook.createCellStyle();
            XSSFFont titleFont = ((XSSFWorkbook) workbook).createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 13);
            titleStyle.setFont(titleFont);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));

            Row metaRow = sheet.createRow(1);
            metaRow.createCell(0).setCellValue(
                    "Generado el: " + LocalDateTime.now().format(dtf) + " | Total registros: " + datos.size());
            sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));

            Row headerRow = sheet.createRow(3);
            String[] columns = { "ID Registro", "ID Usuario", "Tipo de Cambio", "Descripción del Cambio",
                    "Fecha / Hora" };
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 4;
            for (Auditoria a : datos) {
                Row row = sheet.createRow(rowIdx++);

                Cell c0 = row.createCell(0);
                c0.setCellValue(a.getId() != null ? a.getId().toString() : "N/A");
                c0.setCellStyle(cellStyle);

                Cell c1 = row.createCell(1);
                c1.setCellValue(a.getIdUsuario() != null ? a.getIdUsuario().toString() : "N/A");
                c1.setCellStyle(cellStyle);

                Cell c2 = row.createCell(2);
                c2.setCellValue(a.getTipoCambio() != null ? a.getTipoCambio() : "N/A");
                c2.setCellStyle(cellStyle);

                Cell c3 = row.createCell(3);
                c3.setCellValue(a.getCambio() != null ? a.getCambio() : "N/A");
                c3.setCellStyle(cellStyle);

                Cell c4 = row.createCell(4);
                c4.setCellValue(a.getFecha() != null ? a.getFecha().format(dtf) : "N/A");
                c4.setCellStyle(cellStyle);
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    private Specification<Auditoria> buildSpec(AuditoriaFilterDTO filtros) {
        return (root, query, cb) -> {
            if (query != null) query.orderBy(cb.desc(root.get("fecha")));
            if (filtros == null) return cb.conjunction();

            List<Predicate> predicates = new ArrayList<>();

            if (filtros.tipoCambio() != null && !filtros.tipoCambio().isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("tipoCambio")),
                        filtros.tipoCambio().toLowerCase()));
            }
            if (filtros.idUsuario() != null) {
                predicates.add(cb.equal(root.get("idUsuario"), filtros.idUsuario()));
            }
            if (filtros.fechaDesde() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("fecha"), filtros.fechaDesde()));
            }
            if (filtros.fechaHasta() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("fecha"), filtros.fechaHasta()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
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
