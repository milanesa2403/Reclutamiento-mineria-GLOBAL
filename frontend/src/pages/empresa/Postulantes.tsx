import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import {
    cambiarEtapa,
    ETAPAS,
    listarCandidatos,
    NOMBRE_ETAPA,
    urlCvCandidato,
    type Candidato,
    type EstadoPostulacion,
} from '../../api/postulaciones.ts'
import { fecha, listarMisConvocatorias, type Convocatoria } from '../../api/convocatorias.ts'
import { textoError } from '../../api/client.ts'
import Cargando from '../../components/Cargando.tsx'

export default function Postulantes() {
    const id = Number(useParams().id)
    const [lista, setLista] = useState<Candidato[] | null>(null)
    const [conv, setConv] = useState<Convocatoria | null>(null)
    const [filtro, setFiltro] = useState<EstadoPostulacion | null>(null)
    const [error, setError] = useState<string | null>(null)

    useEffect(() => {
        listarCandidatos(id).then(setLista).catch((e) => setError(textoError(e)))
        listarMisConvocatorias().then((l) => setConv(l.find((c) => c.id === id) ?? null)).catch(() => undefined)
    }, [id])

    const etapa = async (c: Candidato, estado: EstadoPostulacion) => {
        setError(null)
        try {
            const nuevo = await cambiarEtapa(c.idPostulacion, estado)
            setLista((actual) => actual?.map((x) => (x.idPostulacion === c.idPostulacion ? nuevo : x)) ?? null)
        } catch (e) {
            setError(textoError(e))
        }
    }

    const verCv = async (c: Candidato) => {
        try {
            window.open((await urlCvCandidato(c.idPostulacion)).url, '_blank', 'noopener')
        } catch (e) {
            setError(textoError(e))
        }
    }

    const cuenta = (e: EstadoPostulacion | null) => lista?.filter((c) => !e || c.estado === e).length ?? 0
    const visibles = lista?.filter((c) => !filtro || c.estado === filtro) ?? []
    const puesto = conv?.puesto ?? 'Convocatoria'

    return (
        <div className="pagina">
            <p className="migas"><Link to="/empresa">Mis convocatorias</Link> / {puesto}</p>
            <div className="titulo">
                <div>
                    <h1>Postulantes {lista && <span>({lista.length})</span>}</h1>
                    {conv && (
                        <p>
                            {conv.puesto} - {conv.campamento} - {conv.vacantes} {conv.vacantes === 1 ? 'vacante' : 'vacantes'}
                            {conv.fechaCierre ? ` - cierra ${fecha(conv.fechaCierre)}` : ''}
                        </p>
                    )}
                </div>
            </div>
            {error && <div className="aviso error">{error}</div>}
            {lista === null && !error ? (
                <Cargando mensaje="Cargando postulantes" />
            ) : lista && (
                <div className="con-lado">
                    <nav className="lado" aria-label="Filtrar por etapa">
                        <h3>Etapa</h3>
                        {[null, ...ETAPAS].map((e) => (
                            <button key={e ?? 'todos'} type="button" className={filtro === e ? 'activo' : ''}
                                    aria-pressed={filtro === e} onClick={() => setFiltro(e)}>
                                {e ? NOMBRE_ETAPA[e] : 'Todos'} <span>{cuenta(e)}</span>
                            </button>
                        ))}
                    </nav>
                    {visibles.length === 0 ? (
                        <div className="vacio">
                            {lista.length === 0 ? 'Todavía nadie postuló a esta convocatoria.' : 'No hay postulantes en esta etapa.'}
                        </div>
                    ) : (
                        <div className="tabla-movil">
                            <table className="tabla">
                                <thead>
                                <tr><th style={{ width: '30%' }}>Postulante</th><th>Contacto</th><th>Postuló</th><th>CV</th><th>Etapa</th></tr>
                                </thead>
                                <tbody>
                                {visibles.map((c) => (
                                    <tr key={c.idPostulacion} className={c.estado === 'DESCARTADO' ? 'atenuada' : ''}>
                                        <td>
                                            <b>{c.nombres} {c.apellidos}</b>
                                            {c.resumenProfesional && <div className="m">{c.resumenProfesional.length > 90 ? `${c.resumenProfesional.slice(0, 90)}...` : c.resumenProfesional}</div>}
                                        </td>
                                        <td className="m">{c.correo}<br />{c.telefono}</td>
                                        <td>{fecha(c.fechaPostulacion)}</td>
                                        <td>
                                            {c.tieneCv
                                                ? <button type="button" className="b2 chico" onClick={() => void verCv(c)}>Ver CV</button>
                                                : <span className="m">Sin CV</span>}
                                        </td>
                                        <td>
                                            <select aria-label={`Etapa de ${c.nombres}`} value={c.estado}
                                                    onChange={(e) => void etapa(c, e.target.value as EstadoPostulacion)}>
                                                {ETAPAS.map((e) => (
                                                    <option key={e} value={e} disabled={e === 'POSTULADO'}>{NOMBRE_ETAPA[e]}</option>
                                                ))}
                                            </select>
                                        </td>
                                    </tr>
                                ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </div>
            )}
        </div>
    )
}
