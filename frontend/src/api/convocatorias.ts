import { api, dato, lista } from './client.ts'
import type { Ubicacion } from './ubigeo.ts'

export type TipoConvocatoria = 'PLANILLA_COMPLETA' | 'PARADA_PLANTA'
export type EstadoConvocatoria = 'BORRADOR' | 'PUBLICADA' | 'CERRADA'

export const NOMBRE_TIPO: Record<TipoConvocatoria, string> = {
    PLANILLA_COMPLETA: 'Planilla completa',
    PARADA_PLANTA: 'Parada de planta',
}

export interface ConvocatoriaRequest {
    tipo: TipoConvocatoria
    puesto: string
    campamento: string
    turno: string
    descripcion: string
    requisitosObligatorios: string
    experienciaMinimaAnios: number | null
    fechaInicioLabores: string | null
    fechaFinLabores: string | null
    fechaCierre: string | null
    codigoUbigeo: string
    direccion: string | null
    vacantes: number | null
}

export interface Convocatoria {
    id: number
    tipo: TipoConvocatoria
    puesto: string
    campamento: string
    turno: string
    descripcion: string
    requisitosObligatorios: string
    experienciaMinimaAnios: number | null
    fechaInicioLabores: string | null
    fechaFinLabores: string | null
    fechaCierre: string | null
    estado: EstadoConvocatoria
    fechaPublicacion: string | null
    ubicacion: Ubicacion | null
    direccion: string | null
    vacantes: number
    empresa: { id: number; razonSocial: string; pais: string | null; sectorMinero: string | null }
    totalPostulaciones: number | null
}

const EMPRESA = '/api/empresa/convocatorias'

export const listarMisConvocatorias = () => lista<Convocatoria>(api.get(EMPRESA))

export const publicarConvocatoria = (datos: ConvocatoriaRequest) => dato<Convocatoria>(api.post(EMPRESA, datos))

export const cerrarConvocatoria = (id: number) => dato<Convocatoria>(api.post(`${EMPRESA}/${id}/cerrar`))

export const buscarConvocatorias = (texto?: string) =>
    lista<Convocatoria>(api.get('/api/public/convocatorias', { params: texto ? { texto } : undefined }))

export function fecha(iso: string | null | undefined): string {
    if (!iso) return ''
    const [anio, mes, dia] = iso.slice(0, 10).split('-')
    return `${dia}/${mes}/${anio}`
}

export const obtenerConvocatoria = (id: number) => dato<Convocatoria>(api.get(`/api/public/convocatorias/${id}`))

export function cierraPronto(iso: string | null | undefined): boolean {
    if (!iso) return false
    const dias = (new Date(`${iso.slice(0, 10)}T23:59:59`).getTime() - Date.now()) / 86400000
    return dias >= 0 && dias <= 3
}
