package com.mineria.reclutamiento.modules.postulacion.dto.response;

import com.mineria.reclutamiento.modules.postulacion.entity.EstadoPostulacion;
import java.time.LocalDateTime;

public record CandidatoResponse(
        Long idPostulacion,
        String nombres,
        String apellidos,
        String correo,
        String telefono,
        String pais,
        String resumenProfesional,
        boolean tieneCv,
        EstadoPostulacion estado,
        LocalDateTime fechaPostulacion,
        LocalDateTime fechaCambioEstado
) {
}
