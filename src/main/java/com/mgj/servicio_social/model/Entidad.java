package com.mgj.servicio_social.model;

import com.mgj.servicio_social.model.enums.EstadoEntidad;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "ss_entidad", schema = "ss")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Entidad implements ModeloGenerico {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "nit", nullable = false)
    private String nit;

    @Column(name = "image")
    private String image;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "direccion", nullable = false)
    private String direccion;

    @Column(name = "telefono", nullable = false)
    private String telefono;

    @Column(name = "caracter", nullable = false)
    private String caracter;

    @Column(name = "tipo", nullable = false)
    private String tipo;

    @Column(name = "activo", nullable = false)
    private Boolean activo;

    @Column(name = "meta_horas")
    private Double metaHoras;

    @Column(name = "representante_legal")
    private String representanteLegal;

    @Column(name = "url_convenio")
    private String urlConvenio;

    @Column(name = "url_certificados")
    private String urlCertificados;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    @Builder.Default
    private EstadoEntidad estado = EstadoEntidad.PENDIENTE_VALIDACION;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_municipio", nullable = false)
    @ToString.Exclude
    private Municipio municipio;

    public void aplicarCambios(Entidad origen) {
        this.nit = origen.getNit();
        this.nombre = origen.getNombre();
        this.direccion = origen.getDireccion();
        this.telefono = origen.getTelefono();
        this.caracter = origen.getCaracter();
        this.tipo = origen.getTipo();
        this.activo = origen.getActivo();
        this.municipio = origen.getMunicipio();
        this.representanteLegal = origen.getRepresentanteLegal();
        this.urlConvenio = origen.getUrlConvenio();
        this.urlCertificados = origen.getUrlCertificados();
        if (origen.getImage() != null) {
            this.image = origen.getImage();
        }
    }

    public void iniciarRegistro() {
        this.estado = EstadoEntidad.PENDIENTE_VALIDACION;
        this.activo = false;
    }

    public void cambiarEstado(EstadoEntidad nuevoEstado, boolean nuevoActivo) {
        this.estado = nuevoEstado;
        this.activo = nuevoActivo;
    }

    public boolean esActiva() {
        return Boolean.TRUE.equals(this.activo);
    }
}
