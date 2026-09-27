package com.mgj.servicio_social.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.Subselect;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Entity
@Immutable
@Subselect("SELECT * FROM ss.v_seguimiento_estudiantes")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class VistaSeguimientoEstudiante {

    @Id
    @Column(name = "estudiante_id")
    private UUID estudianteId;

    @Column(name = "nombre_completo")
    private String nombreCompleto;

    @Column(name = "grado")
    private String grado;

    @Column(name = "grado_id")
    private UUID gradoId;

    @Column(name = "identificacion")
    private String identificacion;

    @Column(name = "id_ent_edu")
    private UUID entidadEduId;

    @Column(name = "entidad_nombre")
    private String entidadNombre;

    @Column(name = "horas_validadas")
    private Double horasValidadas;

    @Column(name = "horas_totales")
    private Double horasTotales;

    @Column(name = "estado")
    private String estado;

    @Column(name = "ultima_actividad")
    private LocalDateTime ultimaActividad;

    public double porcentajeProgreso() {
        return (horasTotales != null && horasTotales > 0 && horasValidadas != null)
                ? (horasValidadas * 100.0) / horasTotales
                : 0.0;
    }

    public boolean tieneAlertaCritica(LocalDateTime fechaLimite) {
        return ultimaActividad == null || ultimaActividad.isBefore(fechaLimite);
    }

    public boolean coincideConBusqueda(String criterioBusqueda) {
        if (criterioBusqueda == null || criterioBusqueda.isBlank()) {
            return true;
        }
        String criterioNormalizado = criterioBusqueda.trim().toLowerCase(Locale.ROOT);
        boolean coincideNombre = nombreCompleto != null && nombreCompleto.toLowerCase(Locale.ROOT).contains(criterioNormalizado);
        boolean coincideDocumento = identificacion != null && identificacion.contains(criterioBusqueda.trim());
        return coincideNombre || coincideDocumento;
    }
}
