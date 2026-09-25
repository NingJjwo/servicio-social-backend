package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.EstadoPostulacion;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class PostulacionEstudianteEstadoTest {

    private static final Timestamp FECHA_ACEPTADO =
            Timestamp.valueOf(LocalDateTime.of(2026, 9, 1, 10, 0));

    private static Stream<Arguments> tablaDeEstados() {
        return Stream.of(
                Arguments.of(false, false, null, EstadoPostulacion.PENDIENTE),
                Arguments.of(true, false, FECHA_ACEPTADO, EstadoPostulacion.ACEPTADA),
                Arguments.of(false, false, FECHA_ACEPTADO, EstadoPostulacion.FINALIZADA),
                Arguments.of(false, true, null, EstadoPostulacion.RECHAZADA),
                Arguments.of(true, true, FECHA_ACEPTADO, EstadoPostulacion.RECHAZADA)
        );
    }

    @ParameterizedTest(name = "estado={0} rechazado={1} fechaAceptado={2} -> {3}")
    @MethodSource("tablaDeEstados")
    @DisplayName("estadoActual resuelve la tabla completa de estados")
    void estadoActual_resuelveLaTabla(boolean estado, boolean rechazado, Timestamp fechaAceptado,
                                      EstadoPostulacion esperado) {
        PostulacionEstudiante p = PostulacionEstudiante.builder()
                .estado(estado)
                .rechazado(rechazado)
                .fechaAceptado(fechaAceptado)
                .build();

        assertThat(p.estadoActual()).isEqualTo(esperado);
    }

    @Test
    @DisplayName("rechazar tras aceptar deja rechazado=true y estado=false conservando fechaAceptado")
    void rechazar_persisteFlagsNoContradictorios() {
        PostulacionEstudiante p = PostulacionEstudiante.builder()
                .estado(true)
                .rechazado(false)
                .fechaAceptado(FECHA_ACEPTADO)
                .build();

        p.rechazar();

        assertThat(p.getRechazado()).isTrue();
        assertThat(p.getEstado()).isFalse();
        assertThat(p.getFechaAceptado()).isEqualTo(FECHA_ACEPTADO);
        assertThat(p.estadoActual()).isEqualTo(EstadoPostulacion.RECHAZADA);
        assertThat(p.esAceptadaOFinalizada()).isFalse();
    }

    @Test
    @DisplayName("esAceptadaOFinalizada es true para ACEPTADA y FINALIZADA, false para RECHAZADA y PENDIENTE")
    void esAceptadaOFinalizada_comportamiento() {
        PostulacionEstudiante aceptada = PostulacionEstudiante.builder()
                .estado(true).rechazado(false).fechaAceptado(FECHA_ACEPTADO).build();
        PostulacionEstudiante finalizada = PostulacionEstudiante.builder()
                .estado(false).rechazado(false).fechaAceptado(FECHA_ACEPTADO).build();
        PostulacionEstudiante pendiente = PostulacionEstudiante.builder()
                .estado(false).rechazado(false).build();
        PostulacionEstudiante rechazada = PostulacionEstudiante.builder()
                .estado(false).rechazado(true).build();

        assertThat(aceptada.esAceptadaOFinalizada()).isTrue();
        assertThat(finalizada.esAceptadaOFinalizada()).isTrue();
        assertThat(pendiente.esAceptadaOFinalizada()).isFalse();
        assertThat(rechazada.esAceptadaOFinalizada()).isFalse();

        assertThat(pendiente.esPendiente()).isTrue();
        assertThat(aceptada.esPendiente()).isFalse();
        assertThat(finalizada.esFinalizada()).isTrue();
        assertThat(aceptada.esFinalizada()).isFalse();
        assertThat(rechazada.esRechazada()).isTrue();
        assertThat(aceptada.esRechazada()).isFalse();
    }
}