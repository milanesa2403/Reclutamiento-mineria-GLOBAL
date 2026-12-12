package com.mineria.reclutamiento.modules.postulacion.entity;

import com.mineria.reclutamiento.core.exception.BadRequestException;
import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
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
import java.time.LocalDateTime;
import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "postulacion")
public class Postulacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_postulacion")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_convocatoria", nullable = false, updatable = false)
    private Convocatoria convocatoria;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_postulante", nullable = false, updatable = false)
    private Postulante postulante;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoPostulacion estado = EstadoPostulacion.POSTULADO;

    @CreationTimestamp
    @Column(name = "fecha_postulacion", nullable = false, updatable = false)
    private LocalDateTime fechaPostulacion;

    @Column(name = "fecha_cambio_estado")
    private LocalDateTime fechaCambioEstado;

    protected Postulacion() {
    }

    public Postulacion(Convocatoria convocatoria, Postulante postulante) {
        this.convocatoria = convocatoria;
        this.postulante = postulante;
    }

    public void cambiarEstado(EstadoPostulacion nuevo, LocalDateTime ahora) {
        if (nuevo == null || !nuevo.loDecideLaEmpresa()) {
            throw new BadRequestException("Estado no válido: usa EN_REVISION, ENTREVISTA, ACEPTADO o DESCARTADO.");
        }
        this.estado = nuevo;
        this.fechaCambioEstado = ahora;
    }

    public Long getId() { return id; }
    public Convocatoria getConvocatoria() { return convocatoria; }
    public Postulante getPostulante() { return postulante; }
    public EstadoPostulacion getEstado() { return estado; }
    public LocalDateTime getFechaPostulacion() { return fechaPostulacion; }
    public LocalDateTime getFechaCambioEstado() { return fechaCambioEstado; }
}
