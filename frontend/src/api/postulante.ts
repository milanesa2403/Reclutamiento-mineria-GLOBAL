import { api, dato, TIMEOUT_LARGO_MS } from './client.ts'
import type { TipoDocumento } from '../utils/documentos.ts'

export interface RegistroPostulanteRequest {
    pais: string
    tipoDocumento: TipoDocumento
    numeroDocumento: string
    nombres: string
    apellidos: string
    telefono: string
}

export async function registrarPostulante(datos: RegistroPostulanteRequest): Promise<void> {
    await api.post('/api/auth/register/postulante', datos, { timeout: TIMEOUT_LARGO_MS })
}

export interface UrlTemporal {
    url: string
    expiraEnSegundos: number
}

export interface PerfilPostulante {
    pais: string
    tipoDocumento: string
    dni: string
    nombres: string
    apellidos: string
    correo: string
    telefono: string
    direccion: string | null
    resumenProfesional: string | null
    tieneCv: boolean
}

export interface ActualizarPerfilRequest {
    telefono: string
    direccion: string | null
    resumenProfesional: string | null
}

export const MAX_BYTES_CV = 5 * 1024 * 1024

export const obtenerMiPerfil = () => dato<PerfilPostulante>(api.get('/api/postulantes/me'))

export const actualizarMiPerfil = (datos: ActualizarPerfilRequest) =>
    dato<PerfilPostulante>(api.put('/api/postulantes/me', datos))

export function subirCv(archivo: File) {
    const datos = new FormData()
    datos.append('archivo', archivo)
    return dato<PerfilPostulante>(api.post('/api/postulantes/me/cv', datos, { timeout: TIMEOUT_LARGO_MS }))
}

export const urlMiCv = () => dato<UrlTemporal>(api.get('/api/postulantes/me/cv/url'))
