package com.mineria.reclutamiento.modules.convocatoria.dto;

import com.mineria.reclutamiento.modules.convocatoria.entity.Convocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.EstadoConvocatoria;
import com.mineria.reclutamiento.modules.convocatoria.entity.TipoConvocatoria;
import com.mineria.reclutamiento.modules.ubigeo.dto.UbicacionResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ConvocatoriaResponse(
        Long id,
        TipoConvocatoria tipo,
        String puesto,
        String campamento,
        String turno,
        String descripcion,
        String requisitosObligatorios,
        Short experienciaMinimaAnios,
        LocalDate fechaInicioLabores,
        LocalDate fechaFinLabores,
        LocalDate fechaCierre,
        EstadoConvocatoria estado,
        LocalDateTime fechaPublicacion,
        UbicacionResponse ubicacion,
        String direccion,
        int vacantes,
        Empresa empresa,
        Long totalPostulaciones
) {

    public record Empresa(Long id, String razonSocial, String pais, String sectorMinero) {
    }

    public static ConvocatoriaResponse de(Convocatoria c, Long totalPostulaciones) {
        var e = c.getEmpresa();
        return new ConvocatoriaResponse(
                c.getId(), c.getTipo(), c.getPuesto(), c.getCampamento(), c.getTurno(), c.getDescripcion(),
                c.getRequisitosObligatorios(), c.getExperienciaMinimaAnios(), c.getFechaInicioLabores(),
                c.getFechaFinLabores(), c.getFechaCierre(), c.getEstado(), c.getFechaPublicacion(),
                UbicacionResponse.de(c.getUbigeo()), c.getDireccion(), c.getVacantes(),
                new Empresa(e.getId(), e.getRazonSocial(), e.getPais(),
                        e.getSectorMinero() != null ? e.getSectorMinero().getNombre() : null),
                totalPostulaciones);
    }
}
