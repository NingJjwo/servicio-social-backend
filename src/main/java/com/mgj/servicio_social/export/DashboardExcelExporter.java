package com.mgj.servicio_social.export;

import com.mgj.servicio_social.model.VistaSeguimientoEstudiante;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.stream.IntStream;

@Slf4j
@Component
public class DashboardExcelExporter {

    private static final String SHEET_NAME = "Seguimiento Estudiantes";
    private static final String[] COLUMNS = {
            "Identificación", "Nombre", "Grado", "Entidad", "Horas Validadas", "Horas Totales", "% Progreso", "Estado"
    };

    public byte[] export(List<VistaSeguimientoEstudiante> data) {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet(SHEET_NAME);

            CellStyle headerStyle = createHeaderStyle(workbook);
            populateHeaderRow(sheet.createRow(0), headerStyle);
            populateDataRows(sheet, data);
            autoSizeColumns(sheet);

            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            log.error("[Dashboard] Error al generar reporte Excel", e);
            throw new RuntimeException("Error al generar el reporte Excel de seguimiento: " + e.getMessage(), e);
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle headerStyle = workbook.createCellStyle();
        XSSFFont font = ((XSSFWorkbook) workbook).createFont();
        font.setBold(true);
        headerStyle.setFont(font);
        return headerStyle;
    }

    private void populateHeaderRow(Row headerRow, CellStyle headerStyle) {
        for (int i = 0; i < COLUMNS.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(COLUMNS[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private void populateDataRows(Sheet sheet, List<VistaSeguimientoEstudiante> data) {
        int rowIdx = 1;
        for (VistaSeguimientoEstudiante v : data) {
            Row row = sheet.createRow(rowIdx++);
            populateRow(row, v);
        }
    }

    private void populateRow(Row row, VistaSeguimientoEstudiante v) {
        row.createCell(0).setCellValue(v.getIdentificacion());
        row.createCell(1).setCellValue(v.getNombreCompleto());
        row.createCell(2).setCellValue(v.getGrado());
        row.createCell(3).setCellValue(v.getEntidadNombre());
        row.createCell(4).setCellValue(v.getHorasValidadas() != null ? v.getHorasValidadas() : 0.0);
        row.createCell(5).setCellValue(v.getHorasTotales() != null ? v.getHorasTotales() : 0.0);
        double progreso = (v.getHorasTotales() != null && v.getHorasTotales() > 0 && v.getHorasValidadas() != null)
                ? (v.getHorasValidadas() * 100.0) / v.getHorasTotales()
                : 0.0;
        row.createCell(6).setCellValue(progreso);
        row.createCell(7).setCellValue(v.getEstado());
    }

    private void autoSizeColumns(Sheet sheet) {
        IntStream.range(0, COLUMNS.length).forEach(sheet::autoSizeColumn);
    }
}
