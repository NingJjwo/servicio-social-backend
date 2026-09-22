package com.mgj.servicio_social.export;

import com.mgj.servicio_social.model.Auditoria;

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
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.IntStream;

@Slf4j
@Component
public class AuditoriaExcelExporter implements AuditoriaExporter {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private static final String[] HEADERS = {
            "ID Registro", "ID Usuario", "Tipo de Cambio", "Descripción del Cambio", "Fecha / Hora"
    };

    @Override
    public byte[] export(List<Auditoria> data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Auditoría");
            ExcelStyles styles = createStyles(workbook);

            addTitleAndMetaRows(sheet, styles, data.size());
            addHeaderRow(sheet, styles.headerStyle());
            addDataRows(sheet, styles.cellStyle(), data);
            autoSizeColumns(sheet);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("[AUDITORIA] Error al generar Excel", e);
            throw new RuntimeException("Error al generar el reporte Excel de auditoría: " + e.getMessage(), e);
        }
    }

    private ExcelStyles createStyles(Workbook workbook) {
        return new ExcelStyles(
                buildHeaderStyle(workbook),
                buildCellStyle(workbook),
                buildTitleStyle(workbook)
        );
    }

    private CellStyle buildHeaderStyle(Workbook workbook) {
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
        return headerStyle;
    }

    private CellStyle buildCellStyle(Workbook workbook) {
        CellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setBorderBottom(BorderStyle.THIN);
        cellStyle.setBorderTop(BorderStyle.THIN);
        cellStyle.setBorderLeft(BorderStyle.THIN);
        cellStyle.setBorderRight(BorderStyle.THIN);
        cellStyle.setWrapText(true);
        return cellStyle;
    }

    private CellStyle buildTitleStyle(Workbook workbook) {
        CellStyle titleStyle = workbook.createCellStyle();
        XSSFFont titleFont = ((XSSFWorkbook) workbook).createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 13);
        titleStyle.setFont(titleFont);
        return titleStyle;
    }

    private void addTitleAndMetaRows(Sheet sheet, ExcelStyles styles, int totalRecords) {
        Row titleRow = sheet.createRow(0);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("REPORTE DE AUDITORÍA DEL SISTEMA — ServiSocial");
        titleCell.setCellStyle(styles.titleStyle());
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 4));

        Row metaRow = sheet.createRow(1);
        metaRow.createCell(0).setCellValue(
                "Generado el: " + LocalDateTime.now().format(DATE_FORMATTER) + " | Total registros: " + totalRecords);
        sheet.addMergedRegion(new CellRangeAddress(1, 1, 0, 4));
    }

    private void addHeaderRow(Sheet sheet, CellStyle headerStyle) {
        Row headerRow = sheet.createRow(3);
        IntStream.range(0, HEADERS.length).forEach(i -> {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(headerStyle);
        });
    }

    private void addDataRows(Sheet sheet, CellStyle cellStyle, List<Auditoria> data) {
        int rowIdx = 4;
        for (Auditoria a : data) {
            Row row = sheet.createRow(rowIdx++);
            String[] values = extractRowValues(a);
            for (int i = 0; i < values.length; i++) {
                Cell cell = row.createCell(i);
                cell.setCellValue(values[i]);
                cell.setCellStyle(cellStyle);
            }
        }
    }

    private String[] extractRowValues(Auditoria a) {
        return new String[] {
                a.getId() != null ? a.getId().toString() : "N/A",
                a.getIdUsuario() != null ? a.getIdUsuario().toString() : "N/A",
                a.getTipoCambio() != null ? a.getTipoCambio() : "N/A",
                a.getCambio() != null ? a.getCambio() : "N/A",
                a.getFecha() != null ? a.getFecha().format(DATE_FORMATTER) : "N/A"
        };
    }

    private void autoSizeColumns(Sheet sheet) {
        IntStream.range(0, HEADERS.length).forEach(sheet::autoSizeColumn);
    }

    private record ExcelStyles(CellStyle headerStyle, CellStyle cellStyle, CellStyle titleStyle) {
    }
}
