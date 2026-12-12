package com.mineria.reclutamiento.modules.postulante.repository;

import com.mineria.reclutamiento.modules.postulante.entity.Postulante;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostulanteRepository extends JpaRepository<Postulante, Long> {

    Optional<Postulante> findByPersonaIdPersona(Long idPersona);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Postulante p where p.idPostulante = :id")
    Optional<Postulante> bloquear(@Param("id") Long id);
}
