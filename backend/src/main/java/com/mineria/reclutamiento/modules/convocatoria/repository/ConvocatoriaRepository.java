package com.mineria.reclutamiento.modules.convocatoria.repository;

import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ConvocatoriaRepository extends JpaRepository<Convocatoria, Long>, JpaSpecificationExecutor<Convocatoria> {

    @Query("select x from Convocatoria x where x.empresa.id = ?1 order by x.fechaCreacion desc")
    List<Convocatoria> deEmpresa(Long idEmpresa);
}
