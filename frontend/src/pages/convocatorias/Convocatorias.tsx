import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { buscarConvocatorias, cierraPronto, fecha, NOMBRE_TIPO, type Convocatoria, type TipoConvocatoria } from '../../api/convocatorias.ts'
import { listarMisPostulaciones } from '../../api/postulaciones.ts'
import { obtenerMiPerfil } from '../../api/postulante.ts'
import { formatearUbicacion } from '../../api/ubigeo.ts'
import { textoError } from '../../api/client.ts'
import Cargando from '../../components/Cargando.tsx'

export default function Convocatorias({ postulante = false }: { postulante?: boolean }) {
    const [parametros, setParametros] = useSearchParams()
    const [convocatorias, setConvocatorias] = useState<Convocatoria[] | null>(null)
    const [texto, setTexto] = useState('')
    const [postuladas, setPostuladas] = useState<Set<number>>(new Set())
    const [tieneCv, setTieneCv] = useState(true)
    const [error, setError] = useState<string | null>(null)
    const tipo = (parametros.get('tipo') ?? '') as TipoConvocatoria | ''

    const buscar = async (filtro?: string) => {
        setConvocatorias(null)
        try {
            setConvocatorias(await buscarConvocatorias(filtro))
        } catch (e) {
            setConvocatorias([])
            setError(textoError(e))
        }
    }

    useEffect(() => {
        void buscar()
        if (postulante) {
            obtenerMiPerfil().then((p) => setTieneCv(p.tieneCv)).catch(() => setTieneCv(true))
            listarMisPostulaciones()
                .then((lista) => setPostuladas(new Set(lista.map((p) => p.idConvocatoria))))
                .catch(() => undefined)
        }
    }, [postulante])

    const visibles = useMemo(
        () => convocatorias?.filter((c) => !tipo || c.tipo === tipo) ?? null,
        [convocatorias, tipo],
    )

    const enviar = (e: FormEvent) => {
        e.preventDefault()
        setError(null)
        void buscar(texto.trim())
    }

    const cambiarTipo = (valor: string) => {
        const nuevos = new URLSearchParams(parametros)
        if (valor) nuevos.set('tipo', valor)
        else nuevos.delete('tipo')
        setParametros(nuevos, { replace: true })
    }

    return (
        <div className="pagina">
            <div className="titulo">
                <div>
                    <h1>Convocatorias abiertas {visibles && <span>({visibles.length})</span>}</h1>
                    <p>Ofertas de empresas del sector minero.</p>
                </div>
            </div>
            <form className="buscador" onSubmit={enviar}>
                <input value={texto} onChange={(e) => setTexto(e.target.value)}
                       placeholder="Buscar por puesto, campamento o empresa" aria-label="Buscar convocatorias" />
                <select value={tipo} onChange={(e) => cambiarTipo(e.target.value)} aria-label="Tipo de convocatoria"
                        style={{ width: 200 }}>
                    <option value="">Todos los tipos</option>
                    {(Object.keys(NOMBRE_TIPO) as TipoConvocatoria[]).map((t) => (
                        <option key={t} value={t}>{NOMBRE_TIPO[t]}</option>
                    ))}
                </select>
                <button type="submit" className="b1">Buscar</button>
            </form>
            {error && <div className="aviso error">{error}</div>}
            {postulante && !tieneCv && (
                <div className="aviso atencion">
                    Para postular primero sube tu CV en PDF en <Link to="/postulante/perfil">Mi perfil y CV</Link>.
                </div>
            )}
            {visibles === null ? (
                <Cargando mensaje="Cargando convocatorias" />
            ) : visibles.length === 0 ? (
                <div className="vacio">No hay convocatorias abiertas con ese filtro.</div>
            ) : (
                <div className="tabla-movil">
                    <table className="tabla">
                        <thead>
                        <tr><th style={{ width: '38%' }}>Puesto</th><th>Tipo</th><th>Lugar</th><th>Turno</th><th>Vacantes</th><th>Cierra</th></tr>
                        </thead>
                        <tbody>
                        {visibles.map((c) => (
                            <tr key={c.id}>
                                <td>
                                    <Link to={`/convocatorias/${c.id}`} className="enlace-azul">{c.puesto}</Link>
                                    <div className="m">{c.empresa.razonSocial} - {c.campamento}</div>
                                    {postuladas.has(c.id) && <div className="m" style={{ color: 'var(--ok)', fontWeight: 600 }}>Ya postulaste</div>}
                                </td>
                                <td className="m">{NOMBRE_TIPO[c.tipo]}</td>
                                <td>{formatearUbicacion(c.ubicacion)}</td>
                                <td>{c.turno}</td>
                                <td>{c.vacantes}</td>
                                <td className={cierraPronto(c.fechaCierre) ? 'cierra-pronto' : ''}>{fecha(c.fechaCierre) || '-'}</td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    )
}
