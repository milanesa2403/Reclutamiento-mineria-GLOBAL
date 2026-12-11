import { api } from './client.ts'

export interface PerfilEmpresa {
    idEmpresa: number
    pais: string
    identificadorFiscal: string
    razonSocial: string
    direccion: string | null
    telefono: string | null
    correoCorporativo: string
    sectorMinero: string | null
    nombresRepresentante: string
    apellidosRepresentante: string
    cargoRepresentante: string | null
}

export async function obtenerPerfilEmpresa(): Promise<PerfilEmpresa> {
    return (await api.get<PerfilEmpresa>('/api/empresa/perfil')).data
}
