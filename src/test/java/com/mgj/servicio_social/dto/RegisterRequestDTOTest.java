package com.mgj.servicio_social.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("RegisterRequestDTO - business rules")
class RegisterRequestDTOTest {

    @Test
    @DisplayName("rolPredeterminado: idEntidadSs overrides grado and entidadEducativa")
    void rolPredeterminado_entidadSsGana() {
        RegisterRequestDTO request = dto(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), LocalDate.now(), true);

        assertThat(request.rolPredeterminado()).isEqualTo("Entidad");
    }

    @Test
    @DisplayName("rolPredeterminado: sin grado y con entidadEducativa asigna Coordinador")
    void rolPredeterminado_coordinador() {
        RegisterRequestDTO request = dto(null, UUID.randomUUID(), null, LocalDate.now(), true);

        assertThat(request.rolPredeterminado()).isEqualTo("Coordinador");
    }

    @Test
    @DisplayName("rolPredeterminado: con grado asigna Estudiante")
    void rolPredeterminado_estudiante_conGrado() {
        RegisterRequestDTO request = dto(UUID.randomUUID(), UUID.randomUUID(), null, LocalDate.now(), true);

        assertThat(request.rolPredeterminado()).isEqualTo("Estudiante");
    }

    @Test
    @DisplayName("rolPredeterminado: sin grado, sin entidad y sin entidadSs asigna Estudiante")
    void rolPredeterminado_estudiante_todoNulo() {
        RegisterRequestDTO request = dto(null, null, null, LocalDate.now(), true);

        assertThat(request.rolPredeterminado()).isEqualTo("Estudiante");
    }

    @Test
    @DisplayName("esMenor: exactamente 18 años no es menor")
    void esMenor_cumpleAniosHoyNoEsMenor() {
        RegisterRequestDTO request = dto(null, null, null, LocalDate.now().minusYears(18), true);

        assertThat(request.esMenor()).isFalse();
    }

    @Test
    @DisplayName("esMenor: un día antes de cumplir 18 sigue siendo menor")
    void esMenor_unDiaAntesDeLos18EsMenor() {
        LocalDate birthday = LocalDate.now().minusYears(18).plusDays(1);
        RegisterRequestDTO request = dto(null, null, null, birthday, true);

        assertThat(request.esMenor()).isTrue();
    }

    @Test
    @DisplayName("esMenor: sin fecha de nacimiento no es menor")
    void esMenor_sinFechaNacimiento() {
        RegisterRequestDTO request = dto(null, null, null, null, true);

        assertThat(request.esMenor()).isFalse();
    }

    @Test
    @DisplayName("correoNormalizado: recorta y pasa a minúsculas")
    void correoNormalizado() {
        RegisterRequestDTO request = new RegisterRequestDTO(
                "1000000008", UUID.randomUUID(), "Jisoo", "Kim", "5550000", "Calle 1",
                "  Jisoo@Example.COM  ", "Password123", "F",
                null, null, null, LocalDate.now(), true, null);

        assertThat(request.correoNormalizado()).isEqualTo("jisoo@example.com");
    }

    @Test
    @DisplayName("aceptaConsentimiento: null y false equivalen a no-consentimiento")
    void aceptaConsentimiento_nullYFalseSonFalse() {
        assertThat(dto(null, null, null, LocalDate.now(), null).aceptaConsentimiento()).isFalse();
        assertThat(dto(null, null, null, LocalDate.now(), false).aceptaConsentimiento()).isFalse();
        assertThat(dto(null, null, null, LocalDate.now(), true).aceptaConsentimiento()).isTrue();
    }

    private RegisterRequestDTO dto(UUID idGrado, UUID idEntidadEducativa, UUID idEntidadSs,
            LocalDate fechaNacimiento, Boolean aceptaTerminos) {
        return new RegisterRequestDTO(
                "1000000008", UUID.randomUUID(), "Jisoo", "Kim", "5550000", "Calle 1",
                "jisoo@example.com", "Password123", "F",
                idGrado, idEntidadEducativa, idEntidadSs, fechaNacimiento, aceptaTerminos, null);
    }
}