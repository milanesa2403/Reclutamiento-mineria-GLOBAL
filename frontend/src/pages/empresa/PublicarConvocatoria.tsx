import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { NOMBRE_TIPO, publicarConvocatoria, type TipoConvocatoria } from '../../api/convocatorias.ts'
import { erroresPorCampo, textoError } from '../../api/client.ts'
import SelectorUbigeo, { UBIGEO_VACIO, type ValorUbigeo } from '../../components/SelectorUbigeo.tsx'

const INICIAL = {
    tipo: 'PLANILLA_COMPLETA' as TipoConvocatoria,
    puesto: '',
    campamento: '',
    turno: '',
    descripcion: '',
    requisitosObligatorios: '',
    experienciaMinimaAnios: '',
    vacantes: '1',
    fechaInicioLabores: '',
    fechaFinLabores: '',
    fechaCierre: '',
    direccion: '',
}

type Campo = keyof typeof INICIAL

const numero = (v: string) => (v.trim() === '' ? null : Number(v))
const textoONulo = (v: string) => (v.trim() === '' ? null : v.trim())

export default function PublicarConvocatoria() {
    const navigate = useNavigate()
    const [form, setForm] = useState(INICIAL)
    const [ubigeo, setUbigeo] = useState<ValorUbigeo>(UBIGEO_VACIO)
    const [errores, setErrores] = useState<Record<string, string>>({})
    const [error, setError] = useState<string | null>(null)
    const [enviando, setEnviando] = useState(false)
    const parada = form.tipo === 'PARADA_PLANTA'
    const hoy = new Date(Date.now() - new Date().getTimezoneOffset() * 60000).toISOString().slice(0, 10)

    const cambiar = (campo: Campo) => (e: { target: { value: string } }) => {
        setForm({ ...form, [campo]: e.target.value })
        if (errores[campo]) setErrores({ ...errores, [campo]: '' })
    }

    const enviar = async (e: FormEvent) => {
        e.preventDefault()
        setError(null)
        if (!ubigeo.distrito) {
            setErrores({ ...errores, codigoUbigeo: 'Elige el distrito.' })
            return
        }
        setEnviando(true)
        try {
            await publicarConvocatoria({
                tipo: form.tipo,
                puesto: form.puesto.trim(),
                campamento: form.campamento.trim(),
                turno: form.turno.trim(),
                descripcion: form.descripcion.trim(),
                requisitosObligatorios: form.requisitosObligatorios.trim(),
                experienciaMinimaAnios: numero(form.experienciaMinimaAnios),
                vacantes: numero(form.vacantes),
                fechaInicioLabores: parada ? textoONulo(form.fechaInicioLabores) : null,
                fechaFinLabores: parada ? textoONulo(form.fechaFinLabores) : null,
                fechaCierre: textoONulo(form.fechaCierre),
                codigoUbigeo: ubigeo.distrito,
                direccion: textoONulo(form.direccion),
            })
            navigate('/empresa')
        } catch (err) {
            const porCampo = erroresPorCampo(err)
            setErrores(porCampo)
            setError(Object.keys(porCampo).length > 0 ? 'Revisa los campos marcados.' : textoError(err))
        } finally {
            setEnviando(false)
        }
    }

    const campo = (id: Campo, etiqueta: string, props: Record<string, unknown> = {}) => (
        <div className="campo">
            <label htmlFor={id}>{etiqueta}</label>
            <input id={id} value={form[id]} onChange={cambiar(id)} aria-invalid={errores[id] ? true : undefined} {...props} />
            {errores[id] && <p className="error">{errores[id]}</p>}
        </div>
    )

    const area = (id: Campo, etiqueta: string, placeholder: string) => (
        <div className="campo">
            <label htmlFor={id}>{etiqueta}</label>
            <textarea id={id} rows={4} required maxLength={4000} value={form[id]} placeholder={placeholder}
                      onChange={cambiar(id)} aria-invalid={errores[id] ? true : undefined} />
            {errores[id] && <p className="error">{errores[id]}</p>}
        </div>
    )

    return (
        <div className="pagina angosta">
            <p className="migas"><Link to="/empresa">Mis convocatorias</Link> / Publicar</p>
            <div className="titulo">
                <div>
                    <h1>Publicar convocatoria</h1>
                    <p>Se publica de inmediato y los postulantes la ven en el listado.</p>
                </div>
            </div>
            <form className="caja o" onSubmit={(e) => void enviar(e)}>
                <h3 className="seccion-form">El puesto</h3>
                <div className="g2">
                    <div className="campo">
                        <label htmlFor="tipo">Tipo</label>
                        <select id="tipo" value={form.tipo} onChange={cambiar('tipo')}>
                            {(Object.keys(NOMBRE_TIPO) as TipoConvocatoria[]).map((t) => (
                                <option key={t} value={t}>{NOMBRE_TIPO[t]}</option>
                            ))}
                        </select>
                    </div>
                    {campo('puesto', 'Puesto', { required: true, maxLength: 150, placeholder: 'Operador de camión minero' })}
                    {campo('campamento', 'Campamento o unidad minera', { required: true, maxLength: 150 })}
                    {campo('turno', 'Turno', { required: true, maxLength: 50, placeholder: '14x7' })}
                    {campo('vacantes', 'Vacantes', { type: 'number', min: 1, max: 999 })}
                    {campo('experienciaMinimaAnios', 'Experiencia mínima (años)', { type: 'number', min: 0, max: 50 })}
                </div>
                {area('descripcion', 'Descripción', 'Funciones del puesto')}
                {area('requisitosObligatorios', 'Requisitos', 'Licencias, certificaciones, experiencia...')}
                <h3 className="seccion-form" style={{ marginTop: 18 }}>Lugar y fechas</h3>
                <div className="g3">
                    <SelectorUbigeo valor={ubigeo} onChange={(v) => { setUbigeo(v); setErrores({ ...errores, codigoUbigeo: '' }) }}
                                    etiquetas={['Departamento', 'Provincia', 'Distrito']} claseCampo="campo" idBase="ubigeo" />
                </div>
                {errores.codigoUbigeo && <p className="error" style={{ marginTop: -6, marginBottom: 10, color: 'var(--error)', fontSize: 12 }}>{errores.codigoUbigeo}</p>}
                {campo('direccion', 'Dirección o referencia (opcional)', { maxLength: 255 })}
                <div className="g3">
                    {parada && campo('fechaInicioLabores', 'Inicio de labores', { type: 'date', required: true })}
                    {parada && campo('fechaFinLabores', 'Fin de labores', { type: 'date', required: true })}
                    {campo('fechaCierre', 'Cierre de postulaciones (opcional)', { type: 'date', min: hoy })}
                </div>
                {error && <div className="aviso error">{error}</div>}
                <div style={{ textAlign: 'right' }}>
                    <button type="submit" className="b1" disabled={enviando}>
                        {enviando ? 'Publicando...' : 'Publicar convocatoria'}
                    </button>
                </div>
            </form>
        </div>
    )
}
