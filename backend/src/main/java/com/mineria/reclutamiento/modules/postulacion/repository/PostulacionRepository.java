package com.mineria.reclutamiento.modules.postulacion.repository;

import com.mineria.reclutamiento.modules.postulacion.entity.Postulacion;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PostulacionRepository extends JpaRepository<Postulacion, Long> {

    @Query("select case when count(x) > 0 then true else false end from Postulacion x where x.convocatoria.id = ?1 and x.postulante.idPostulante = ?2")
    boolean existe(Long idConvocatoria, Long idPostulante);

    @Query("select x from Postulacion x where x.postulante.idPostulante = ?1 order by x.fechaPostulacion desc")
    List<Postulacion> delPostulante(Long idPostulante);

    @Query("select x from Postulacion x where x.convocatoria.id = ?1 order by x.fechaPostulacion")
    List<Postulacion> deConvocatoria(Long idConvocatoria);

    long countByConvocatoria_Id(Long idConvocatoria);
}
