package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaFilterDTO;
import com.mgj.servicio_social.dto.auditoriaDTO.AuditoriaResponseDTO;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.Auditoria;
import com.mgj.servicio_social.repository.AuditoriaRepository;
import com.mgj.servicio_social.util.SecurityUtils;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.*;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditoriaService {

    private final AuditoriaRepository auditoriaRepository;

    // ─────────────────────────────────────────────────────────────────────────
    // REGISTRO INTERNO — llamado desde todos los servicios
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Registra una acción de auditoría de forma no-bloqueante.
     * Si el id de usuario no está disponible (ej. registro inicial), se usa un UUID
     * nil.
     */
    @Transactional
    public void registrar(UUID idUsuario, String tipoCambio, String cambio) {
        try {
            UUID uid = (idUsuario != null) ? idUsuario : UUID.fromString("00000000-0000-0000-0000-000000000000");
            // Truncar 'cambio' si supera 255 chars para no romper la BD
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
            // La auditoría nunca debe romper el flujo principal
            log.error("[AUDITORIA] Error al registrar auditoría: {}", e.getMessage(), e);
        }
    }

    /**
     * Variante conveniente que obtiene automáticamente el usuario del contexto de
     * seguridad.
     */
    @Transactional
    public void registrar(String tipoCambio, String cambio) {
        registrar(SecurityUtils.getCurrentUserId(), tipoCambio, cambio);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CONSULTAS — sólo accesibles para Admin
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> findAll(Pageable pageable) {
        return auditoriaRepository.findAll(pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public Page<AuditoriaResponseDTO> findByFiltros(AuditoriaFilterDTO filtros, Pageable pageable) {
        return auditoriaRepository.findAll(buildSpec(filtros), pageable).map(this::toDTO);
    }

    @Transactional(readOnly = true)
    public List<AuditoriaResponseDTO> findByUsuario(UUID idUsuario) {
        return auditoriaRepository.findByIdUsuarioOrderByFechaDesc(idUsuario)
                .stream().map(this::toDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AuditoriaResponseDTO findById(UUID id) {
        return auditoriaRepository.findById(id)
                .map(this::toDTO)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de auditoría no encontrado con ID: " + id));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // REVERTIR — registra la reversión como nueva entrada de auditoría
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * "Revertir" en el contexto de esta auditoría registra el intento de reversión
     * como una nueva entrada. La lógica real de revertir valores requiere que los
     * servicios de dominio sean invocados directamente; aquí sólo se documenta el
     * evento.
     */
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
        return toDTO(reversion);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // EXPORTAR — PDF y Excel
    // ─────────────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public byte[] exportarPdf(AuditoriaFilterDTO filtros) {
        List<Auditoria> datos = auditoriaRepository.findAll(
                buildSpec(filtros),
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "fecha"));
        return buildPdf(datos);
    }

    @Transactional(readOnly = true)
    public byte[] exportarExcel(AuditoriaFilterDTO filtros) throws IOException {
        List<Auditoria> datos = auditoriaRepository.findAll(
                buildSpec(filtros),
                org.springframework.data.domain.Sort.by(
                        org.springframework.data.domain.Sort.Direction.DESC, "fecha"));
        return buildExcel(datos);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // CONSTRUCCIÓN PDF — usando OpenPDF (com.lowagie), igual que CertificadoService
    // ─────────────────────────────────────────────────────────────────────────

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

            // Título
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, colorPrimario);
            Paragraph titulo = new Paragraph("Reporte de Auditoría del Sistema", titleFont);
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(4f);
            document.add(titulo);

            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, colorGris);
            Paragraph subtitulo = new Paragraph(
                    "Generado el "
                            + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd 'de' MMMM 'de' yyyy HH:mm",
                                    new java.util.Locale("es", "CO")))
                            +
                            " | Total de registros: " + datos.size(),
                    subtitleFont);
            subtitulo.setAlignment(Element.ALIGN_CENTER);
            subtitulo.setSpacingAfter(16f);
            document.add(subtitulo);

            // Separador
            PdfPTable sep = new PdfPTable(1);
            sep.setWidthPercentage(100f);
            sep.setSpacingAfter(12f);
            PdfPCell sepCell = new PdfPCell();
            sepCell.setBackgroundColor(colorPrimario);
            sepCell.setFixedHeight(2f);
            sepCell.setBorder(Rectangle.NO_BORDER);
            sep.addCell(sepCell);
            document.add(sep);

            // Tabla de datos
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

            // Hash de integridad al final del documento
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

    // ─────────────────────────────────────────────────────────────────────────
    // CONSTRUCCIÓN EXCEL — igual patrón que DashboardService
    // ─────────────────────────────────────────────────────────────────────────

    private byte[] buildExcel(List<Auditoria> datos) throws IOException {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Auditoría");

            // Estilo de encabezado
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

            // Estilo de celda normal
            CellStyle cellStyle = workbook.createCellStyle();
            cellStyle.setBorderBottom(BorderStyle.THIN);
            cellStyle.setBorderTop(BorderStyle.THIN);
            cellStyle.setBorderLeft(BorderStyle.THIN);
            cellStyle.setBorderRight(BorderStyle.THIN);
            cellStyle.setWrapText(true);

            // Fila de título
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("REPORTE DE AUDITORÍA DEL SISTEMA — ServiSocial");
            CellStyle titleStyle = workbook.createCellStyle();
            XSSFFont titleFont = ((XSSFWorkbook) workbook).createFont();
            titleFont.setBold(true);
            titleFont.setFontHeightInPoints((short) 13);
            titleStyle.setFont(titleFont);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(0, 0, 0, 4));

            // Fila de metadatos
            Row metaRow = sheet.createRow(1);
            metaRow.createCell(0).setCellValue(
                    "Generado el: " + LocalDateTime.now().format(dtf) + " | Total registros: " + datos.size());
            sheet.addMergedRegion(new org.apache.poi.ss.util.CellRangeAddress(1, 1, 0, 4));

            // Fila de encabezados
            Row headerRow = sheet.createRow(3);
            String[] columns = { "ID Registro", "ID Usuario", "Tipo de Cambio", "Descripción del Cambio",
                    "Fecha / Hora" };
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            // Filas de datos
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

            // Auto-ajustar columnas
            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SPECIFICATION — filtrado dinámico sin @Query en el repositorio
    // ─────────────────────────────────────────────────────────────────────────

    private Specification<Auditoria> buildSpec(AuditoriaFilterDTO filtros) {
        return (root, query, cb) -> {
            if (query != null) query.orderBy(cb.desc(root.get("fecha")));
            if (filtros == null) return cb.conjunction();

            java.util.List<Predicate> predicates = new java.util.ArrayList<>();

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

    // ─────────────────────────────────────────────────────────────────────────
    // UTILIDADES
    // ─────────────────────────────────────────────────────────────────────────

    private String calcularHashIntegridad(List<Auditoria> datos) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Auditoria a : datos) {
                sb.append(a.getId()).append(a.getIdUsuario())
                        .append(a.getTipoCambio()).append(a.getCambio()).append(a.getFecha());
            }
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return "hash-no-disponible";
        }
    }

    private AuditoriaResponseDTO toDTO(Auditoria a) {
        return new AuditoriaResponseDTO(
                a.getId(),
                a.getIdUsuario(),
                a.getTipoCambio(),
                a.getCambio(),
                a.getFecha());
    }
}
