package com.mineria.reclutamiento.modules.empresa.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "empresa")
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_empresa")
    private Long id;

    @Column(name = "pais", nullable = false, length = 2)
    private String pais = "PE";

    @Column(name = "ruc", nullable = false, length = 20)
    private String ruc;

    @Column(name = "razon_social", nullable = false, length = 150)
    private String razonSocial;

    @Column(name = "direccion", length = 255)
    private String direccion;

    @Column(name = "telefono", length = 20)
    private String telefono;

    @Column(name = "correo_corporativo", nullable = false, length = 255)
    private String correoCorporativo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_sector_minero", nullable = false)
    private SectorMinero sectorMinero;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoEmpresa estado = EstadoEmpresa.APROBADA;

    public Empresa() {
    }

    public Empresa(String ruc, String razonSocial, String direccion, String telefono, String correoCorporativo,
                   SectorMinero sectorMinero) {
        this.ruc = ruc;
        this.razonSocial = razonSocial;
        this.direccion = direccion;
        this.telefono = telefono;
        this.correoCorporativo = correoCorporativo;
        this.sectorMinero = sectorMinero;
    }

    public Long getId() { return id; }
    public String getPais() { return pais; }
    public void setPais(String pais) { this.pais = pais; }
    public String getRuc() { return ruc; }
    public String getRazonSocial() { return razonSocial; }
    public String getDireccion() { return direccion; }
    public String getTelefono() { return telefono; }
    public String getCorreoCorporativo() { return correoCorporativo; }
    public SectorMinero getSectorMinero() { return sectorMinero; }
    public EstadoEmpresa getEstado() { return estado; }
}
