export type TipoDocumento = 'DNI' | 'PASAPORTE' | 'CARNE_EXTRANJERIA' | 'CEDULA' | 'OTRO'

export const PAISES: { codigo: string; nombre: string }[] = [
  { codigo: 'PE', nombre: 'Perú' },
  { codigo: 'AR', nombre: 'Argentina' },
  { codigo: 'AU', nombre: 'Australia' },
  { codigo: 'BO', nombre: 'Bolivia' },
  { codigo: 'BR', nombre: 'Brasil' },
  { codigo: 'CA', nombre: 'Canadá' },
  { codigo: 'CL', nombre: 'Chile' },
  { codigo: 'CN', nombre: 'China' },
  { codigo: 'CO', nombre: 'Colombia' },
  { codigo: 'EC', nombre: 'Ecuador' },
  { codigo: 'ES', nombre: 'España' },
  { codigo: 'US', nombre: 'Estados Unidos' },
  { codigo: 'MX', nombre: 'México' },
  { codigo: 'PA', nombre: 'Panamá' },
  { codigo: 'PY', nombre: 'Paraguay' },
  { codigo: 'GB', nombre: 'Reino Unido' },
  { codigo: 'ZA', nombre: 'Sudáfrica' },
  { codigo: 'UY', nombre: 'Uruguay' },
  { codigo: 'VE', nombre: 'Venezuela' },
]

const NOMBRE_DOCUMENTO_PAIS: Record<string, string> = {
  PE: 'DNI',
  AR: 'DNI',
  ES: 'DNI',
  CL: 'RUN',
  CO: 'cédula de ciudadanía',
  EC: 'cédula de identidad',
  BO: 'cédula de identidad',
  PY: 'cédula de identidad',
  UY: 'cédula de identidad',
  VE: 'cédula de identidad',
  PA: 'cédula',
  MX: 'CURP',
  BR: 'CPF',
}

export function nombreDocumentoPais(pais: string | null | undefined): string {
  return (pais && NOMBRE_DOCUMENTO_PAIS[pais]) || 'documento de identidad'
}

export function tiposDocumento(pais: string): { valor: TipoDocumento; nombre: string }[] {
  const tipos: { valor: TipoDocumento; nombre: string }[] = [
    { valor: 'DNI', nombre: 'Documento de identidad' },
    { valor: 'PASAPORTE', nombre: 'Pasaporte' },
  ]
  if (pais === 'PE') tipos.push({ valor: 'CARNE_EXTRANJERIA', nombre: 'Carné de extranjería' })
  return tipos
}

export function etiquetaNumeroDocumento(pais: string, tipo: string): string {
  if (tipo === 'PASAPORTE') return 'Número de pasaporte'
  if (tipo === 'CARNE_EXTRANJERIA') return 'Número de carné de extranjería'
  const nombre = nombreDocumentoPais(pais)
  return nombre === 'documento de identidad' ? 'Número de documento' : `Número de ${nombre}`
}

const IDENTIFICADOR_FISCAL: Record<string, string> = {
  PE: 'RUC',
  CL: 'RUT',
  CO: 'NIT',
  BO: 'NIT',
  AR: 'CUIT',
  EC: 'RUC',
  MX: 'RFC',
  BR: 'CNPJ',
  US: 'EIN',
  AU: 'ABN',
  CA: 'Business Number',
  ES: 'NIF',
}

export function nombrePais(codigo: string | null | undefined): string {
  return PAISES.find((p) => p.codigo === codigo)?.nombre ?? codigo ?? ''
}

export function nombreTipoDocumento(tipo: string | null | undefined, pais?: string | null): string {
  if (tipo === 'PASAPORTE') return 'Pasaporte'
  if (tipo === 'CARNE_EXTRANJERIA') return 'Carné de extranjería'
  if (tipo === 'OTRO') return 'Documento'
  const nombre = nombreDocumentoPais(pais)
  return nombre.charAt(0).toUpperCase() + nombre.slice(1)
}

export function nombreIdentificadorFiscal(pais: string | null | undefined): string {
  return (pais && IDENTIFICADOR_FISCAL[pais]) || 'Identificador fiscal'
}

export function normalizarDocumento(valor: string): string {
  return valor.toUpperCase().replace(/\s/g, '')
}

export function problemaDocumento(pais: string, tipo: string, numero: string): string | undefined {
  const limpio = normalizarDocumento(numero)
  if (!tipo) return 'Selecciona el tipo de documento.'
  if (pais === 'PE' && tipo === 'DNI') return /^\d{8}$/.test(limpio) ? undefined : 'El DNI peruano debe tener 8 dígitos.'
  return /^[A-Z0-9-]{5,20}$/.test(limpio) ? undefined : 'El número debe tener entre 5 y 20 letras o números, sin puntos.'
}

export function problemaIdentificadorFiscal(pais: string, numero: string): string | undefined {
  const limpio = normalizarDocumento(numero)
  if (pais === 'PE') return /^20\d{9}$/.test(limpio) ? undefined : 'El RUC de la empresa debe empezar con 20 y tener 11 dígitos.'
  return /^[A-Z0-9-]{5,20}$/.test(limpio) ? undefined : 'Debe tener entre 5 y 20 letras o números, sin puntos.'
}

export function documentoLegible(pais: string | null | undefined, tipo: string | null | undefined, numero: string): string {
  return `${nombreTipoDocumento(tipo, pais)} ${numero}${pais && pais !== 'PE' ? ` (${nombrePais(pais)})` : ''}`
}
