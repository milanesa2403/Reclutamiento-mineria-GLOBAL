import { etiquetaNumeroDocumento, PAISES, tiposDocumento } from '../../utils/documentos.ts'

interface Props {
  prefijo: string
  pais: string
  tipo: string
  numero: string
  errores: { pais?: string; tipo?: string; numero?: string }
  alCambiar: (campo: 'pais' | 'tipo' | 'numero', valor: string) => void
}

export default function SelectorDocumento({ prefijo, pais, tipo, numero, errores, alCambiar }: Props) {
  const id = (sufijo: string) => `${prefijo}${sufijo}`
  const tipos = tiposDocumento(pais)
  const cambiarPais = (valor: string) => {
    alCambiar('pais', valor)
    if (!tiposDocumento(valor).some((t) => t.valor === tipo)) alCambiar('tipo', 'DNI')
  }
  return (
      <div className="g3">
        <div className="campo">
          <label htmlFor={id('Pais')}>País</label>
          <select id={id('Pais')} value={pais} onChange={(e) => cambiarPais(e.target.value)}
                  aria-invalid={errores.pais ? true : undefined}>
            {PAISES.map((p) => <option key={p.codigo} value={p.codigo}>{p.nombre}</option>)}
          </select>
          {errores.pais && <p className="error">{errores.pais}</p>}
        </div>
        <div className="campo">
          <label htmlFor={id('Tipo')}>Tipo de documento</label>
          <select id={id('Tipo')} value={tipo} onChange={(e) => alCambiar('tipo', e.target.value)}
                  aria-invalid={errores.tipo ? true : undefined}>
            {tipos.map((t) => <option key={t.valor} value={t.valor}>{t.nombre}</option>)}
          </select>
          {errores.tipo && <p className="error">{errores.tipo}</p>}
        </div>
        <div className="campo">
          <label htmlFor={id('Numero')}>{etiquetaNumeroDocumento(pais, tipo)}</label>
          <input id={id('Numero')} value={numero} onChange={(e) => alCambiar('numero', e.target.value)} maxLength={20}
                 autoComplete="off" aria-invalid={errores.numero ? true : undefined}
                 aria-describedby={errores.numero ? `${id('Numero')}-error` : undefined} />
          {errores.numero && <p id={`${id('Numero')}-error`} className="error">{errores.numero}</p>}
        </div>
      </div>
  )
}
