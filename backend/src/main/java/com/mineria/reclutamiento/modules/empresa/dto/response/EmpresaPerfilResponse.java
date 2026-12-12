package com.mineria.reclutamiento.modules.empresa.dto.response;

public record EmpresaPerfilResponse(
        Long idEmpresa,
        String pais,
        String identificadorFiscal,
        String razonSocial,
        String direccion,
        String telefono,
        String correoCorporativo,
        String sectorMinero,
        String nombresRepresentante,
        String apellidosRepresentante,
        String cargoRepresentante
) {
}
