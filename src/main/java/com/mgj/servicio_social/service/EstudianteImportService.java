package com.mgj.servicio_social.service;

import com.mgj.servicio_social.dto.RegisterRequestDTO;
import com.mgj.servicio_social.dto.estudianteimport.EstudianteImportResultadoDTO;
import com.mgj.servicio_social.exception.BadRequestException;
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
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class EstudianteImportService {

    private static final DataFormatter FORMATTER = new DataFormatter();
    private static final int HEADER_ROW = 0;

    public static final List<String> ENCABEZADOS = List.of(
            "Nombres", "Apellidos", "Tipo de Documento", "Número de Documento",
            "Género", "Correo", "Grado", "Teléfono", "Dirección",
            "Fecha de Nacimiento", "Acudiente"
    );

    private final UsuarioRepository usuarioRepository;
    private final TipoIdentificacionRepository tipoIdentificacionRepository;
    private final GradoRepository gradoRepository;

    private final AuthService authService;
    private final EmailService emailService;

    public byte[] generarPlantilla() {
        try (var is = getClass().getResourceAsStream("/plantilla_estudiantes.xlsx")) {
            if (is != null) {
                return is.readAllBytes();
            }
        } catch (Exception ignored) {
        }
        return construirPlantillaDinamica();
    }

    public EstudianteImportResultadoDTO importar(MultipartFile archivo, UUID entidadEduId) {
        validarArchivo(archivo);

        try (Workbook workbook = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet.getPhysicalNumberOfRows() == 0) {
                return EstudianteImportResultadoDTO.vacio();
            }

            validarEncabezados(sheet.getRow(HEADER_ROW));

            if (sheet.getPhysicalNumberOfRows() <= 1) {
                return EstudianteImportResultadoDTO.vacio();
            }

            return procesarFilas(sheet, entidadEduId);
        } catch (IOException e) {
            throw new BadRequestException("No se pudo leer el archivo Excel: " + e.getMessage());
        }
    }

    private void validarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new BadRequestException("Debe adjuntar un archivo Excel");
        }
    }

    private EstudianteImportResultadoDTO procesarFilas(Sheet sheet, UUID entidadEduId) {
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
            if (row == null || estaVacia(row)) continue;

            filasProcesadas++;
            EstudianteImportResultadoDTO.ErrorImportacionDTO error = procesarFila(
                    row, i + 1, tiposIdentificacion, grados, entidadEduId,
                    correosProcesados, identificacionesProcesadas);
            if (error == null) {
                creados++;
            } else {
                omitidos++;
                errores.add(error);
            }
        }

        return new EstudianteImportResultadoDTO(filasProcesadas, creados, omitidos, errores);
    }

    private EstudianteImportResultadoDTO.ErrorImportacionDTO procesarFila(
            Row row,
            int filaNumero,
            Map<String, UUID> tiposIdentificacion,
            Map<String, UUID> grados,
            UUID entidadEduId,
            Set<String> correosProcesados,
            Set<String> identificacionesProcesadas
    ) {
        FilaImportacion fila;
        try {
            fila = FilaImportacion.leer(row, tiposIdentificacion, grados);
        } catch (Exception e) {
            return nuevoError(filaNumero, null, e.getMessage());
        }

        String razonDuplicado = detectarDuplicado(fila, correosProcesados, identificacionesProcesadas);
        if (razonDuplicado != null) {
            return nuevoError(filaNumero, fila.correo(), razonDuplicado);
        }

        try {
            registrarEstudiante(fila, entidadEduId);
            correosProcesados.add(fila.correo().toLowerCase(Locale.ROOT));
            identificacionesProcesadas.add(fila.identificacion());
            return null;
        } catch (Exception e) {
            return nuevoError(filaNumero, fila.correo(), "No se pudo registrar: " + mensajeDe(e));
        }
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

    private Map<String, UUID> cargarTiposIdentificacion() {
        Map<String, UUID> mapa = new HashMap<>();
        for (TipoIdentificacion tipo : tipoIdentificacionRepository.findAll()) {
            String nombre = tipo.getTipo().trim().toUpperCase(Locale.ROOT);
            mapa.put(nombre, tipo.getId());
            String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD)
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
            String nombre = grado.getNombre().trim().toUpperCase(Locale.ROOT);
            mapa.put(nombre, grado.getId());
            String sinTildes = Normalizer.normalize(nombre, Normalizer.Form.NFD)
                    .replaceAll("\\p{M}", "");
            mapa.put(sinTildes, grado.getId());
        }
        return mapa;
    }

    private void validarEncabezados(Row headerRow) {
        if (headerRow == null) {
            throw new BadRequestException("El archivo no tiene encabezados. Descargue la plantilla para el formato correcto.");
        }
        for (int i = 0; i < ENCABEZADOS.size(); i++) {
            Cell cell = headerRow.getCell(i);
            String valor = cell == null ? "" : FORMATTER.formatCellValue(cell).trim();
            if (!ENCABEZADOS.get(i).equalsIgnoreCase(valor)) {
                throw new BadRequestException(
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
        if (correosProcesados.contains(fila.correo().toLowerCase(Locale.ROOT))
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

        RegisterRequestDTO dto = buildRegisterRequest(fila, entidadEduId, clave);

        authService.registrarEstudiante(dto);
        try {
            emailService.sendStudentCredentials(fila.correo(), fila.nombres() + " " + fila.apellidos(), clave);
        } catch (Exception e) {
            log.warn("Usuario creado pero fallo envio de credenciales: {}", e.getMessage());
        }
    }

    private RegisterRequestDTO buildRegisterRequest(FilaImportacion fila, UUID entidadEduId, String clave) {
        return new RegisterRequestDTO(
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
    }

    private boolean estaVacia(Row row) {
        return IntStream.range(0, ENCABEZADOS.size()).noneMatch(i -> {
            Cell cell = row.getCell(i);
            return cell != null && !FORMATTER.formatCellValue(cell).trim().isEmpty();
        });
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
            UUID idTipoIdentificacion = resolverPorMapa(row, 2, tiposIdentificacion, "Tipo de Documento", "Tipo de documento no reconocido");
            String identificacion = texto(row, 3);
            String genero = texto(row, 4);
            String correo = texto(row, 5);
            UUID idGrado = resolverPorMapa(row, 6, grados, "Grado", "Grado no reconocido en la institución");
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

        private static UUID resolverPorMapa(Row row, int idx, Map<String, UUID> mapa, String campo, String mensajeError) {
            String valor = texto(row, idx);
            if (valor.isEmpty()) {
                throw new IllegalArgumentException("El campo " + campo + " es obligatorio");
            }
            UUID matched = mapa.get(valor.toUpperCase(Locale.ROOT));
            if (matched != null) {
                return matched;
            }
            try {
                UUID parsed = UUID.fromString(valor);
                if (mapa.containsValue(parsed)) {
                    return parsed;
                }
            } catch (IllegalArgumentException ignored) {
            }
            throw new IllegalArgumentException(mensajeError + ": '" + valor + "'");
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