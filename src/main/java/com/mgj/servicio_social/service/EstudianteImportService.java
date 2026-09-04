package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.dto.estudianteimport.EstudianteImportResultadoDTO;
import com.mgj.servicio_social.model.Grado;
import com.mgj.servicio_social.model.TipoIdentificacion;
import com.mgj.servicio_social.repository.GradoRepository;
import com.mgj.servicio_social.repository.TipoIdentificacionRepository;
import com.mgj.servicio_social.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class EstudianteImportService {

    private static final DataFormatter FORMATTER = new DataFormatter();
    private static final int HEADER_ROW = 0;

    private final UsuarioRepository usuarioRepository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final GradoRepository gradoRepository;
    private final AuthService authService;
    private final EmailService emailService;

    public static final List<String> ENCABEZADOS = List.of(
            "Nombres", "Apellidos", "Tipo de Documento", "Número de Documento",
            "Género", "Correo", "Grado", "Teléfono", "Dirección",
            "Fecha de Nacimiento", "Acudiente"
    );

    public byte[] generarPlantilla() {
        try (var is = getClass().getResourceAsStream("/plantilla_estudiantes.xlsx")) {
            if (is != null) {
                return is.readAllBytes();
            }
        } catch (Exception ignored) {
        }
        return construirPlantillaDinamica();
    }

    private byte[] construirPlantillaDinamica() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Estudiantes");
            org.apache.poi.ss.usermodel.CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.xssf.usermodel.XSSFFont headerFont = ((XSSFWorkbook) workbook).createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < ENCABEZADOS.size(); i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(ENCABEZADOS.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 22 * 256);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("No se pudo generar la plantilla de estudiantes", e);
        }
    }

    public EstudianteImportResultadoDTO importar(MultipartFile archivo, UUID entidadEduId) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Debe adjuntar un archivo Excel");
        }

        try (Workbook workbook = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() == 0) {
                return EstudianteImportResultadoDTO.vacio();
            }

            validarEncabezados(sheet.getRow(HEADER_ROW));

            if (sheet.getPhysicalNumberOfRows() <= 1) {
                return EstudianteImportResultadoDTO.vacio();
            }

            Map<String, UUID> tiposIdentificacion = cargarTiposIdentificacion();
            Map<String, UUID> grados = cargarGrados(entidadEduId);

            Set<String> correosProcesados = new HashSet<>();
            Set<String> identificacionesProcesadas = new HashSet<>();

            int creados = 0;
            int omitidos = 0;
            int filasProcesadas = 0;
            List<EstudianteImportResultadoDTO.ErrorImportacionDTO> errores = new ArrayList<>();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null || estaVacia(row)) {
                    continue;
                }
                filasProcesadas++;
                int filaNumero = i + 1;

                FilaImportacion fila;
                try {
                    fila = FilaImportacion.leer(row, tiposIdentificacion, grados);
                } catch (Exception e) {
                    omitidos++;
                    errores.add(nuevoError(filaNumero, null, e.getMessage()));
                    continue;
                }

                String razonDuplicado = detectarDuplicado(fila, correosProcesados, identificacionesProcesadas);
                if (razonDuplicado != null) {
                    omitidos++;
                    errores.add(nuevoError(filaNumero, fila.correo(), razonDuplicado));
                    continue;
                }

                try {
                    registrarEstudiante(fila, entidadEduId);
                    correosProcesados.add(fila.correo().toLowerCase());
                    identificacionesProcesadas.add(fila.identificacion());
                    creados++;
                } catch (Exception e) {
                    omitidos++;
                    errores.add(nuevoError(filaNumero, fila.correo(),
                            "No se pudo registrar: " + mensajeDe(e)));
                }
            }

            return new EstudianteImportResultadoDTO(filasProcesadas, creados, omitidos, errores);
        } catch (IOException e) {
            throw new IllegalArgumentException("No se pudo leer el archivo Excel: " + e.getMessage());
        }
    }

    private Map<String, UUID> cargarTiposIdentificacion() {
        Map<String, UUID> mapa = new HashMap<>();
        for (TipoIdentificacion tipo : tipoIdentificacionRepository.findAll()) {
            String nombre = tipo.getTipo().trim().toUpperCase();
            mapa.put(nombre, tipo.getId());
            String sinTildes = java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");
            mapa.put(sinTildes, tipo.getId());

            if (sinTildes.contains("TARJETA") && sinTildes.contains("IDENTIDAD")) {
                mapa.put("TI", tipo.getId());
            } else if (sinTildes.contains("CIUDADANIA")) {
                mapa.put("CC", tipo.getId());
            } else if (sinTildes.contains("EXTRANJERIA")) {
                mapa.put("CE", tipo.getId());
            }
        }
        return mapa;
    }

    private Map<String, UUID> cargarGrados(UUID entidadEduId) {
        Map<String, UUID> mapa = new HashMap<>();
        for (Grado grado : gradoRepository.findByEntidadEducativaId(entidadEduId)) {
            String nombre = grado.getNombre().trim().toUpperCase();
            mapa.put(nombre, grado.getId());
            String sinTildes = java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");
            mapa.put(sinTildes, grado.getId());
        }
        return mapa;
    }

    private void validarEncabezados(Row headerRow) {
        if (headerRow == null) {
            throw new IllegalArgumentException("El archivo no tiene encabezados. Descargue la plantilla para el formato correcto.");
        }
        for (int i = 0; i < ENCABEZADOS.size(); i++) {
            Cell cell = headerRow.getCell(i);
            String valor = cell == null ? "" : FORMATTER.formatCellValue(cell).trim();
            if (!ENCABEZADOS.get(i).equalsIgnoreCase(valor)) {
                throw new IllegalArgumentException(
                        "Encabezado inválido en la columna " + (i + 1) +
                                " (esperado: '" + ENCABEZADOS.get(i) + "', encontrado: '" + valor + "')");
            }
        }
    }

    private String detectarDuplicado(
            FilaImportacion fila,
            Set<String> correosProcesados,
            Set<String> identificacionesProcesadas
    ) {
        if (correosProcesados.contains(fila.correo().toLowerCase())
                || usuarioRepository.findByCorreoIgnoreCase(fila.correo()).isPresent()) {
            return "El correo '" + fila.correo() + "' ya está registrado";
        }
        if (identificacionesProcesadas.contains(fila.identificacion())
                || usuarioRepository.existsByIdentificacion(fila.identificacion())) {
            return "El número de documento '" + fila.identificacion() + "' ya está registrado";
        }
        return null;
    }

    private void registrarEstudiante(FilaImportacion fila, UUID entidadEduId) {
        String clave = generarClaveTemporal();

        RegisterRequestDTO dto = new RegisterRequestDTO(
                fila.identificacion(),
                fila.idTipoIdentificacion(),
                fila.nombres(),
                fila.apellidos(),
                fila.telefono(),
                fila.direccion(),
                fila.correo(),
                clave,
                fila.genero(),
                fila.idGrado(),
                entidadEduId,
                null,
                fila.fechaNacimiento(),
                true,
                fila.acudiente()
        );

        authService.registrarEstudiante(dto);
        try {
            emailService.sendStudentCredentials(fila.correo(), fila.nombres() + " " + fila.apellidos(), clave);
        } catch (Exception e) {
            log.warn("Usuario creado pero fallo envio de credenciales: {}", e.getMessage());
        }
    }

    private boolean estaVacia(Row row) {
        for (int i = 0; i < ENCABEZADOS.size(); i++) {
            Cell cell = row.getCell(i);
            if (cell != null && !FORMATTER.formatCellValue(cell).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static EstudianteImportResultadoDTO.ErrorImportacionDTO nuevoError(int fila, String correo, String razon) {
        return new EstudianteImportResultadoDTO.ErrorImportacionDTO(fila, correo, razon);
    }

    private static String mensajeDe(Exception e) {
        return e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
    }

    private static String generarClaveTemporal() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.append('!').toString();
    }

    private record FilaImportacion(
            String identificacion,
            UUID idTipoIdentificacion,
            String nombres,
            String apellidos,
            String telefono,
            String direccion,
            String correo,
            String genero,
            UUID idGrado,
            LocalDate fechaNacimiento,
            String acudiente
    ) {
        static FilaImportacion leer(
                Row row,
                Map<String, UUID> tiposIdentificacion,
                Map<String, UUID> grados
        ) {
            String nombres = texto(row, 0);
            String apellidos = texto(row, 1);
            UUID idTipoIdentificacion = resolverTipoIdentificacion(row, 2, tiposIdentificacion);
            String identificacion = texto(row, 3);
            String genero = texto(row, 4);
            String correo = texto(row, 5);
            UUID idGrado = resolverGrado(row, 6, grados);
            String telefono = texto(row, 7);
            String direccion = texto(row, 8);
            LocalDate fechaNacimiento = fecha(row, 9);
            String acudiente = textoOpcional(row, 10);

            if (nombres.isEmpty()) throw new IllegalArgumentException("El campo Nombres es obligatorio");
            if (apellidos.isEmpty()) throw new IllegalArgumentException("El campo Apellidos es obligatorio");
            if (identificacion.isEmpty()) throw new IllegalArgumentException("El campo Número de Documento es obligatorio");
            if (genero.isEmpty()) throw new IllegalArgumentException("El campo Género es obligatorio");
            if (correo.isEmpty()) throw new IllegalArgumentException("El campo Correo es obligatorio");
            if (!correo.contains("@")) throw new IllegalArgumentException("El correo '" + correo + "' no es válido");
            if (telefono.isEmpty()) throw new IllegalArgumentException("El campo Teléfono es obligatorio");
            if (direccion.isEmpty()) throw new IllegalArgumentException("El campo Dirección es obligatorio");

            return new FilaImportacion(identificacion, idTipoIdentificacion, nombres, apellidos,
                    telefono, direccion, correo, genero, idGrado, fechaNacimiento, acudiente);
        }

        private static String texto(Row row, int idx) {
            Cell cell = row.getCell(idx);
            return cell == null ? "" : FORMATTER.formatCellValue(cell).trim();
        }

        private static String textoOpcional(Row row, int idx) {
            Cell cell = row.getCell(idx);
            return cell == null ? null : FORMATTER.formatCellValue(cell).trim();
        }

        private static UUID resolverTipoIdentificacion(Row row, int idx, Map<String, UUID> tipos) {
            String valor = texto(row, idx);
            if (valor.isEmpty()) {
                throw new IllegalArgumentException("El campo Tipo de Documento es obligatorio");
            }
            UUID matched = tipos.get(valor.toUpperCase());
            if (matched != null) {
                return matched;
            }
            try {
                UUID parsed = UUID.fromString(valor);
                if (tipos.containsValue(parsed)) {
                    return parsed;
                }
            } catch (IllegalArgumentException ignored) {
            }
            throw new IllegalArgumentException("Tipo de documento no reconocido: '" + valor + "'");
        }

        private static UUID resolverGrado(Row row, int idx, Map<String, UUID> grados) {
            String valor = texto(row, idx);
            if (valor.isEmpty()) {
                throw new IllegalArgumentException("El campo Grado es obligatorio");
            }
            UUID matched = grados.get(valor.toUpperCase());
            if (matched != null) {
                return matched;
            }
            try {
                UUID parsed = UUID.fromString(valor);
                if (grados.containsValue(parsed)) {
                    return parsed;
                }
            } catch (IllegalArgumentException ignored) {
            }
            throw new IllegalArgumentException("Grado no reconocido en la institución: '" + valor + "'");
        }

        private static LocalDate fecha(Row row, int idx) {
            Cell cell = row.getCell(idx);
            if (cell == null) return null;
            if (cell.getCellType() == org.apache.poi.ss.usermodel.CellType.NUMERIC
                    && org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                return cell.getLocalDateTimeCellValue().toLocalDate();
            }
            String valor = FORMATTER.formatCellValue(cell).trim();
            if (valor.isEmpty()) return null;
            try {
                return LocalDate.parse(valor);
            } catch (Exception e) {
                return null;
            }
        }
    }
}
