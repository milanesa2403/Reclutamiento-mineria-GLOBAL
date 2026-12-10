package com.mineria.reclutamiento.modules.postulacion.dto.request;

import jakarta.validation.constraints.NotNull;

public record PostularRequest(
        @NotNull(message = "Indica la convocatoria") Long idConvocatoria
) {
}
