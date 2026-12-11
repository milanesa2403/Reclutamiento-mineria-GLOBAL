package com.mineria.reclutamiento.modules.postulante.entity;

import com.mineria.reclutamiento.modules.persona.entity.Persona;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "postulante")
public class Postulante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_postulante")
    private Long idPostulante;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_persona", nullable = false, unique = true)
    private Persona persona;

    @Column(name = "resumen_profesional", columnDefinition = "TEXT")
    private String resumenProfesional;

    @Column(name = "url_cv", columnDefinition = "TEXT")
    private String urlCv;

    public Postulante() {}

    public Long getIdPostulante() { return idPostulante; }
    public void setIdPostulante(Long idPostulante) { this.idPostulante = idPostulante; }

    public Persona getPersona() { return persona; }
    public void setPersona(Persona persona) { this.persona = persona; }

    public String getResumenProfesional() { return resumenProfesional; }
    public void setResumenProfesional(String resumenProfesional) { this.resumenProfesional = resumenProfesional; }

    public String getUrlCv() { return urlCv; }
    public void setUrlCv(String urlCv) { this.urlCv = urlCv; }
}
