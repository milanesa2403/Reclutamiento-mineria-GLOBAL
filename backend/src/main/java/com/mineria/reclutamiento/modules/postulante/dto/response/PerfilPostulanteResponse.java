package com.mineria.reclutamiento.modules.postulante.dto.response;

public record PerfilPostulanteResponse(
        String pais,
        String tipoDocumento,
        String dni,
        String nombres,
        String apellidos,
        String correo,
        String telefono,
        String direccion,
        String resumenProfesional,
        boolean tieneCv
) {
}
