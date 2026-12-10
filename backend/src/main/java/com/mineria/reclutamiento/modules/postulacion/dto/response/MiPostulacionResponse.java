package com.mineria.reclutamiento.modules.postulacion.dto.response;

import com.mineria.reclutamiento.modules.convocatoria.entity.EstadoConvocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.TipoConvocatoria;
import com.mineria.reclutamiento.modules.postulacion.entity.EstadoPostulacion;
import com.mineria.reclutamiento.modules.ubigeo.dto.UbicacionResponse;
import java.time.LocalDateTime;

public record MiPostulacionResponse(
        Long idPostulacion,
        Long idConvocatoria,
        String puesto,
        String empresa,
        TipoConvocatoria tipo,
        String campamento,
        String turno,
        UbicacionResponse ubicacion,
        EstadoConvocatoria estadoConvocatoria,
        EstadoPostulacion estado,
        LocalDateTime fechaPostulacion,
        LocalDateTime fechaCambioEstado
) {
}
