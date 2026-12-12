package com.mineria.reclutamiento.modules.postulacion.entity;

public enum EstadoPostulacion {
    POSTULADO,
    EN_REVISION,
    ENTREVISTA,
    ACEPTADO,
    DESCARTADO;

    public boolean loDecideLaEmpresa() {
        return this != POSTULADO;
    }
}
