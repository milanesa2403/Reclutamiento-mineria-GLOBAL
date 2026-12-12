import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { ETAPAS, listarMisPostulaciones, NOMBRE_ETAPA, type EstadoPostulacion, type MiPostulacion } from '../../api/postulaciones.ts'
import { fecha, NOMBRE_TIPO } from '../../api/convocatorias.ts'
import { textoError } from '../../api/client.ts'
import Cargando from '../../components/Cargando.tsx'

const AVANCE = ETAPAS.filter((e) => e !== 'DESCARTADO')

function Avance({ estado }: { estado: EstadoPostulacion }) {
    if (estado === 'DESCARTADO') return <span className="m">El proceso terminó para esta convocatoria.</span>
    const actual = AVANCE.indexOf(estado)
    return (
        <div className="avance" aria-label={`Etapa: ${NOMBRE_ETAPA[estado]}`}>
            {AVANCE.map((e, i) => (
                <span key={e} className={i < actual ? 'hecho' : i === actual ? 'actual' : ''}>{NOMBRE_ETAPA[e]}</span>
            ))}
        </div>
    )
}

export default function MisPostulaciones() {
    const [lista, setLista] = useState<MiPostulacion[] | null>(null)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        listarMisPostulaciones().then(setLista).catch((e) => setError(textoError(e)))
    }, [])

    return (
        <div className="pagina">
            <div className="titulo">
                <div>
                    <h1>Mis postulaciones {lista && <span>({lista.length})</span>}</h1>
                    <p>La empresa actualiza la etapa de cada postulación.</p>
                </div>
            </div>
            {error && <div className="aviso error">{error}</div>}
            {lista === null && !error ? (
                <Cargando mensaje="Cargando tus postulaciones" />
            ) : lista?.length === 0 ? (
                <div className="vacio">Aún no postulas. <Link to="/postulante" className="enlace">Ver convocatorias</Link></div>
            ) : lista && (
                <div className="tabla-movil">
                    <table className="tabla">
                        <thead>
                        <tr><th style={{ width: '36%' }}>Convocatoria</th><th>Postulaste</th><th>Etapa</th><th style={{ width: '34%' }}>Avance</th></tr>
                        </thead>
                        <tbody>
                        {lista.map((p) => (
                            <tr key={p.idPostulacion}>
                                <td>
                                    <Link to={`/convocatorias/${p.idConvocatoria}`} className="enlace-azul">{p.puesto}</Link>
                                    <div className="m">{p.empresa} - {NOMBRE_TIPO[p.tipo]}</div>
                                    {p.estadoConvocatoria === 'CERRADA' && <div className="m">Convocatoria cerrada</div>}
                                </td>
                                <td>{fecha(p.fechaPostulacion)}</td>
                                <td><span className={`etapa ${p.estado === 'DESCARTADO' ? 'fin' : ''}`}>{NOMBRE_ETAPA[p.estado]}</span></td>
                                <td><Avance estado={p.estado} /></td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    )
}
