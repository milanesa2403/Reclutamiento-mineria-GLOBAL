export type Rol = 'EMPRESA' | 'POSTULANTE'

export const RUTA_COMPLETAR_REGISTRO = '/registro/completar'

export function homeFor(rol: Rol): string {
  return rol === 'EMPRESA' ? '/empresa' : '/postulante'
}
