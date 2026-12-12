import { api, dato, lista } from './client.ts'
import type { UrlTemporal } from './postulante.ts'
import type { EstadoConvocatoria, TipoConvocatoria } from './convocatorias.ts'
import type { Ubicacion } from './ubigeo.ts'

export type EstadoPostulacion = 'POSTULADO' | 'EN_REVISION' | 'ENTREVISTA' | 'ACEPTADO' | 'DESCARTADO'

export const ETAPAS: EstadoPostulacion[] = ['POSTULADO', 'EN_REVISION', 'ENTREVISTA', 'ACEPTADO', 'DESCARTADO']

export const NOMBRE_ETAPA: Record<EstadoPostulacion, string> = {
    POSTULADO: 'Postulado',
    EN_REVISION: 'En revisión',
    ENTREVISTA: 'Entrevista',
    ACEPTADO: 'Aceptado',
    DESCARTADO: 'Descartado',
}

export interface MiPostulacion {
    idPostulacion: number
    idConvocatoria: number
    puesto: string
    empresa: string
    tipo: TipoConvocatoria
    campamento: string
    turno: string
    ubicacion: Ubicacion | null
    estadoConvocatoria: EstadoConvocatoria
    estado: EstadoPostulacion
    fechaPostulacion: string
    fechaCambioEstado: string | null
}

export interface Candidato {
    idPostulacion: number
    nombres: string
    apellidos: string
    correo: string
    telefono: string
    pais: string | null
    resumenProfesional: string | null
    tieneCv: boolean
    estado: EstadoPostulacion
    fechaPostulacion: string
    fechaCambioEstado: string | null
}

export const postular = (idConvocatoria: number) =>
    dato<MiPostulacion>(api.post('/api/postulaciones', { idConvocatoria }))

export const listarMisPostulaciones = () => lista<MiPostulacion>(api.get('/api/postulaciones/mias'))

export const listarCandidatos = (idConvocatoria: number) =>
    lista<Candidato>(api.get(`/api/empresa/convocatorias/${idConvocatoria}/postulaciones`))

export const cambiarEtapa = (idPostulacion: number, estado: EstadoPostulacion) =>
    dato<Candidato>(api.patch(`/api/empresa/postulaciones/${idPostulacion}/estado`, { estado }))

export const urlCvCandidato = (idPostulacion: number) =>
    dato<UrlTemporal>(api.get(`/api/empresa/postulaciones/${idPostulacion}/cv/url`))
