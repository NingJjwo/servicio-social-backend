package com.mgj.servicio_social.model;

import com.mgj.servicio_social.dto.usuarioDTO.CambioAplicado;
import com.mgj.servicio_social.dto.usuarioDTO.UsuarioUpdateValues;
import com.mgj.servicio_social.util.EmailNormalizer;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

@Entity
@Table(name = "ss_usuario", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Usuario implements ModeloGenerico {

    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "identificacion", nullable = false)
    private String identificacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_tipo_identificacion", nullable = false)
    @ToString.Exclude
    private TipoIdentificacion tipoIdentificacion;

    @Column(name = "nombres", nullable = false)
    private String nombres;

    @Column(name = "apellidos", nullable = false)
    private String apellidos;

    @Column(name = "correo", nullable = false, unique = true)
    private String correo;

    @Column(name = "telefono", nullable = false)
    private String telefono;

    @Column(name = "direccion", nullable = false)
    private String direccion;

    @Column(name = "genero", nullable = false, length = 20)
    private String genero;


    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_edu", nullable = true)
    @ToString.Exclude
    private Entidad entidadEducativa;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_ent_ss", nullable = true)
    @ToString.Exclude
    private Entidad entidadSs;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_grado", nullable = true)
    @ToString.Exclude
    private Grado grado;

    @Column(name = "fecha_nacimiento")
    private LocalDate fechaNacimiento;

    @Column(name = "id_ultima_politica_aceptada")
    private UUID idUltimaPoliticaAceptada;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @JsonIgnore
    @OneToMany(mappedBy = "estudiante", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    private List<ActividadEstudiante> actividades;

    public List<CambioAplicado> aplicarCambios(UsuarioUpdateValues valores) {
        List<CambioAplicado> cambios = new ArrayList<>();

        aplicarCambio(cambios, "identificacion",
                this.identificacion, valores.identificacion(), valores.identificacion(), this::setIdentificacion);

        aplicarCambio(cambios, "tipoIdentificacion",
                tipoDe(this.tipoIdentificacion), tipoDe(valores.tipoIdentificacion()),
                valores.tipoIdentificacion(), this::setTipoIdentificacion);

        aplicarCambio(cambios, "nombres",
                this.nombres, valores.nombres(), valores.nombres(), this::setNombres);

        aplicarCambio(cambios, "apellidos",
                this.apellidos, valores.apellidos(), valores.apellidos(), this::setApellidos);

        aplicarCambio(cambios, "correo",
                this.correo, valores.correo(), valores.correo(), this::setCorreo);

        aplicarCambio(cambios, "telefono",
                this.telefono, valores.telefono(), valores.telefono(), this::setTelefono);

        aplicarCambio(cambios, "direccion",
                this.direccion, valores.direccion(), valores.direccion(), this::setDireccion);

        aplicarCambio(cambios, "entidadEducativa",
                entidadDe(this.entidadEducativa), entidadDe(valores.entidadEducativa()),
                valores.entidadEducativa(), this::setEntidadEducativa);

        aplicarCambio(cambios, "entidadSs",
                entidadDe(this.entidadSs), entidadDe(valores.entidadSs()),
                valores.entidadSs(), this::setEntidadSs);

        aplicarCambio(cambios, "grado",
                gradoDe(this.grado), gradoDe(valores.grado()),
                valores.grado(), this::setGrado);

        aplicarCambio(cambios, "activo",
                String.valueOf(this.activo), String.valueOf(valores.activo()),
                valores.activo(), this::setActivo);

        return cambios;
    }

    private <T> void aplicarCambio(List<CambioAplicado> cambios, String label,
            String antes, String despues, T valorNuevo, Consumer<T> setter) {
        if (Objects.equals(antes, despues)) {
            return;
        }
        cambios.add(new CambioAplicado(label, antes, despues));
        setter.accept(valorNuevo);
    }

    public boolean esCoordinadorEdu() {
        return Boolean.TRUE.equals(activo) && grado == null && entidadSs == null && entidadEducativa != null;
    }

    public String nombreCompleto() {
        String nombresProps = nombres != null ? nombres : "";
        String apellidosProps = apellidos != null ? apellidos : "";
        return (nombresProps + " " + apellidosProps).trim();
    }

    public boolean perteneceAEntidad(UUID entidadId) {
        if (entidadId == null) {
            return false;
        }
        boolean esEdu = entidadEducativa != null && entidadId.equals(entidadEducativa.getId());
        boolean esSs = entidadSs != null && entidadId.equals(entidadSs.getId());
        return esEdu || esSs;
    }

    public boolean perteneceAEntidadEducativa(UUID entidadId) {
        return entidadId != null && entidadEducativa != null && entidadId.equals(entidadEducativa.getId());
    }

    public boolean esActivo() {
        return Boolean.TRUE.equals(activo);
    }

    public boolean correoDifiereDe(String correo) {
        return correo != null && !correo.equalsIgnoreCase(this.correo);
    }

    public boolean desactivar() {
        if (!esActivo()) {
            return false;
        }
        this.activo = false;
        return true;
    }

    public Optional<UUID> idEntidadSs() {
        return Optional.ofNullable(entidadSs).map(Entidad::getId);
    }

    public Optional<UUID> idEntidadEducativa() {
        return Optional.ofNullable(entidadEducativa).map(Entidad::getId);
    }

    public boolean aceptoPolitica(UUID politicaId) {
        return idUltimaPoliticaAceptada != null && idUltimaPoliticaAceptada.equals(politicaId);
    }

    public void registrarAceptacion(UUID politicaId) {
        this.idUltimaPoliticaAceptada = politicaId;
    }

    public void anonimizar() {
        String correoAnonimo = "ANONIMO_" + id.toString().substring(0, 8) + "@anonimo.com";
        this.nombres = "Usuario";
        this.apellidos = "Anonimizado";
        this.identificacion = "00000000";
        this.correo = correoAnonimo;
        this.telefono = "0000000000";
        this.direccion = "N/A";
        this.activo = false;
    }

    @PrePersist
    @PreUpdate
    void normalizarCorreo() {
        this.correo = EmailNormalizer.normalize(this.correo);
    }

    private static String tipoDe(TipoIdentificacion tipo) {
        return tipo == null ? null : tipo.getTipo();
    }

    private static String entidadDe(Entidad entidad) {
        return entidad == null ? null : entidad.getNombre();
    }

    private static String gradoDe(Grado grado) {
        return grado == null ? null : grado.getNombre();
    }
}