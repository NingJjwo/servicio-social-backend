package com.mgj.servicio_social.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mgj.servicio_social.dto.dashboard.*;
import com.mgj.servicio_social.exception.BadRequestException;
import com.mgj.servicio_social.exception.ResourceNotFoundException;
import com.mgj.servicio_social.model.*;
import com.mgj.servicio_social.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final DashboardRepository dashboardRepository;
    private final UsuarioRepository usuarioRepository;
    private final ConfiguracionRepository configuracionRepository;
    private final ActividadEstudianteRepository actividadEstudianteRepository;
    private final EntidadRepository entidadRepository;
    private final CertificadoTrazabilidadRepository certificadoTrazabilidadRepository;

    private static final String META_CLAVE = "META_HORAS_SS";

    @Transactional(readOnly = true)
    public ResumenDashboardDTO getResumen(UUID idEntEdu, UUID idCoordinador) {
        List<Object[]> counts = dashboardRepository.countByEstado(idEntEdu, idCoordinador);
        long total = 0;
        long completados = 0;
        long enProceso = 0;
        long sinIniciar = 0;

        for (Object[] row : counts) {
            String estado = (String) row[0];
            long count = (long) row[1];
            total += count;
            if ("Finalizado".equals(estado)) completados = count;
            else if ("En proceso".equals(estado)) enProceso = count;
            else if ("Iniciado".equals(estado)) sinIniciar = count;
        }

        double cumplimiento = total > 0 ? Math.round(((double) completados / total * 100.0) * 100.0) / 100.0 : 0;

        return ResumenDashboardDTO.builder()
                .totalEstudiantes(total)
                .completados(completados)
                .enProceso(enProceso)
                .sinIniciar(sinIniciar)
                .porcentajeCumplimientoGlobal(cumplimiento)
                .build();
    }

    @Transactional(readOnly = true)
    public List<SeguimientoEstudianteDTO> getSeguimiento(UUID idEntEdu, UUID idCoordinador, String grado, String busqueda) {
        final String fGrado = (grado != null && grado.trim().isEmpty()) ? null : grado;
        final String fBusqueda = (busqueda != null && busqueda.trim().isEmpty()) ? null : busqueda;

        LocalDateTime ago = LocalDateTime.now().minusMonths(1);
        
        return dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(idCoordinador))
                .filter(v -> fGrado == null || fGrado.equalsIgnoreCase(v.getGrado()))
                .filter(v -> fBusqueda == null || 
                             (v.getNombreCompleto() != null && v.getNombreCompleto().toLowerCase().contains(fBusqueda.toLowerCase())) || 
                             (v.getIdentificacion() != null && v.getIdentificacion().contains(fBusqueda)))
                .map(v -> SeguimientoEstudianteDTO.builder()
                        .estudianteId(v.getEstudianteId())
                        .nombre(v.getNombreCompleto())
                        .grado(v.getGrado())
                        .entidadNombre(v.getEntidadNombre() != null ? v.getEntidadNombre() : "Sin Asignar")
                        .horasValidadas(v.getHorasValidadas())
                        .horasTotales(v.getHorasTotales())
                        .porcentajeProgreso(v.getHorasTotales() > 0 ? (v.getHorasValidadas() * 100.0) / v.getHorasTotales() : 0)
                        .estado(v.getEstado())
                        .alertaCritica(v.getUltimaActividad() == null || v.getUltimaActividad().isBefore(ago))
                        .validado(certificadoTrazabilidadRepository
                                .existsByEstudianteIdAndEvento(v.getEstudianteId(), "VALIDADO_INSTITUCION"))
                        .ultimaActividad(v.getUltimaActividad())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public EstadisticasDashboardDTO getEstadisticas(UUID idEntEdu) {
        String[] nombresMeses = {"Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio", 
                                "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"};

        List<EstadisticasDashboardDTO.EvolucionMensual> evolucion = dashboardRepository.getEvolucionMensual(idEntEdu).stream()
                .map(row -> {
                    int mesNum = ((Number) row[0]).intValue();
                    String mesNombre = (mesNum >= 1 && mesNum <= 12) ? nombresMeses[mesNum - 1] : "Mes " + mesNum;
                    return new EstadisticasDashboardDTO.EvolucionMensual(mesNombre, ((Number) row[1]).doubleValue());
                })
                .collect(Collectors.toList());

        List<Object[]> cumplimientoGrado = dashboardRepository.getPromedioCumplimientoPorGrado(idEntEdu);
        List<EstadisticasDashboardDTO.CumplimientoPorGrado> cumplimiento = cumplimientoGrado.stream()
                .map(row -> new EstadisticasDashboardDTO.CumplimientoPorGrado((String) row[0], ((Double) row[1]).intValue()))
                .collect(Collectors.toList());

        List<EstadisticasDashboardDTO.TopEntidad> top = dashboardRepository.getTopEntidades(idEntEdu).stream()
                .map(row -> new EstadisticasDashboardDTO.TopEntidad(
                        (String) row[0], 
                        ((Number) row[1]).doubleValue(), 
                        ((Number) row[2]).longValue()
                ))
                .collect(Collectors.toList());

        return EstadisticasDashboardDTO.builder()
                .evolucionMensual(evolucion)
                .cumplimientoPorGrado(cumplimiento)
                .topEntidades(top)
                .build();
    }

    @Transactional(readOnly = true)
    public DetalleEstudianteDTO getDetalleEstudiante(UUID id) {
        Usuario u = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Estudiante no encontrado con ID: " + id));
        List<ActividadEstudiante> activities = actividadEstudianteRepository.findByEstudiante_Id(id);

        DetalleEstudianteDTO.Perfil perfil = new DetalleEstudianteDTO.Perfil(u.getIdentificacion(), u.getCorreo(), u.getTelefono());
        
        DetalleEstudianteDTO.EntidadInfo entidad = u.getEntidadSs() != null ? 
            new DetalleEstudianteDTO.EntidadInfo(u.getEntidadSs().getNombre(), "Pendiente") : null;

        List<DetalleEstudianteDTO.BitacoraItem> bitacora = activities.stream()
                .sorted((a, b) -> b.getActividad().getHoraInicio().compareTo(a.getActividad().getHoraInicio()))
                .limit(10)
                .map(ae -> new DetalleEstudianteDTO.BitacoraItem(
                        ae.getActividad().getHoraInicio().format(DateTimeFormatter.ISO_DATE),
                        ae.getActividad().getTitulo(),
                        ae.getHorasValidadas() != null ? ae.getHorasValidadas().doubleValue() : 0.0,
                        ae.getAsistencia() ? "Validado" : "Inasistencia"
                ))
                .collect(Collectors.toList());

        return DetalleEstudianteDTO.builder()
                .perfil(perfil)
                .entidad(entidad)
                .bitacoraReciente(bitacora)
                .build();
    }

    @Transactional
    public void updateMetaHoras(UUID idEntEdu, String valor) {
        Entidad entidad = entidadRepository.findById(idEntEdu)
                .orElseThrow(() -> new ResourceNotFoundException("Entidad no encontrada con ID: " + idEntEdu));
        try {
            entidad.setMetaHoras(Double.parseDouble(valor));
            entidadRepository.save(entidad);
        } catch (NumberFormatException e) {
            throw new BadRequestException("El valor de la meta debe ser un número válido: " + valor);
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportExcel(UUID idEntEdu, UUID idCoordinador) throws IOException {
        List<VistaSeguimientoEstudiante> data = dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(idCoordinador))
                .collect(Collectors.toList());
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Seguimiento Estudiantes");

            Row headerRow = sheet.createRow(0);
            String[] columns = {"Identificación", "Nombre", "Grado", "Entidad", "Horas Validadas", "Horas Totales", "% Progreso", "Estado"};
            CellStyle headerStyle = workbook.createCellStyle();
            XSSFFont font = ((XSSFWorkbook) workbook).createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (VistaSeguimientoEstudiante v : data) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(v.getIdentificacion());
                row.createCell(1).setCellValue(v.getNombreCompleto());
                row.createCell(2).setCellValue(v.getGrado());
                row.createCell(3).setCellValue(v.getEntidadNombre());
                row.createCell(4).setCellValue(v.getHorasValidadas());
                row.createCell(5).setCellValue(v.getHorasTotales());
                row.createCell(6).setCellValue(v.getHorasTotales() > 0 ? (v.getHorasValidadas() * 100.0) / v.getHorasTotales() : 0);
                row.createCell(7).setCellValue(v.getEstado());
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    @Transactional(readOnly = true)
    public byte[] exportPdf(UUID idEntEdu, UUID idCoordinador) {
        List<VistaSeguimientoEstudiante> data = dashboardRepository.findByEntidadEduId(idEntEdu).stream()
                .filter(v -> !v.getEstudianteId().equals(idCoordinador))
                .collect(Collectors.toList());
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            PdfWriter writer = PdfWriter.getInstance(document, out);
            
            writer.setPageEvent(new com.lowagie.text.pdf.PdfPageEventHelper() {
                @Override
                public void onEndPage(com.lowagie.text.pdf.PdfWriter writer, Document document) {
                    com.lowagie.text.pdf.PdfContentByte cb = writer.getDirectContent();
                    String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
                    Phrase footer = new Phrase("Exportado el: " + fecha, FontFactory.getFont(FontFactory.HELVETICA, 10, new java.awt.Color(150, 150, 150)));
                    com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT, footer, document.right(), document.bottom() - 10, 0);
                }
            });
            
            document.open();
            try {
                com.lowagie.text.Image img = com.lowagie.text.Image.getInstance("C:/Users/Marian Pabon/OneDrive/Desktop/servicio-social-microfrontend/public/full-logo.png");
                img.scaleToFit(180, 80);
                img.setAlignment(Element.ALIGN_CENTER);
                img.setSpacingAfter(15f);
                document.add(img);
            } catch (Exception e) {
                // Ignore image error
            }

            Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new java.awt.Color(30, 41, 59));
            Paragraph p = new Paragraph("Reporte de Seguimiento Estudiantil", font);
            p.setAlignment(Paragraph.ALIGN_CENTER);
            p.setSpacingAfter(20f);
            document.add(p);

            PdfPTable table = new PdfPTable(new float[]{1.5f, 3f, 2f, 3f, 1f, 1f, 1f, 2f});
            table.setWidthPercentage(100f);

            String[] headers = {"Identificación", "Nombre", "Grado", "Entidad", "H. Val", "H. Tot", "%", "Estado"};
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new java.awt.Color(107, 33, 168));
            java.awt.Color headerBg = new java.awt.Color(243, 232, 255);

            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, headerFont));
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cell.setBackgroundColor(headerBg);
                cell.setPadding(8f);
                cell.setBorderWidth(0.5f);
                cell.setBorderColor(new java.awt.Color(216, 180, 254));
                table.addCell(cell);
            }

            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 9, new java.awt.Color(55, 65, 81));
            boolean alternate = false;

            for (VistaSeguimientoEstudiante v : data) {
                java.awt.Color rowBg = alternate ? new java.awt.Color(249, 250, 251) : java.awt.Color.WHITE;

                String[] values = {
                    v.getIdentificacion(),
                    v.getNombreCompleto(),
                    v.getGrado(),
                    v.getEntidadNombre(),
                    String.valueOf(v.getHorasValidadas()),
                    String.valueOf(v.getHorasTotales()),
                    String.format("%.1f%%", v.getHorasTotales() > 0 ? (v.getHorasValidadas() * 100.0) / v.getHorasTotales() : 0),
                    v.getEstado()
                };

                for (String val : values) {
                    PdfPCell c = new PdfPCell(new Phrase(val != null ? val : "", cellFont));
                    c.setBackgroundColor(rowBg);
                    c.setHorizontalAlignment(Element.ALIGN_CENTER);
                    c.setVerticalAlignment(Element.ALIGN_MIDDLE);
                    c.setPadding(6f);
                    c.setBorderWidth(0.5f);
                    c.setBorderColor(new java.awt.Color(229, 231, 235));
                    table.addCell(c);
                }
                alternate = !alternate;
            }

            document.add(table);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error inesperado al generar el PDF del reporte");
        }
    }
}
