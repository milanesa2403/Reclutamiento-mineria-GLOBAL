import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { fecha, NOMBRE_TIPO, obtenerConvocatoria, type Convocatoria } from '../../api/convocatorias.ts'
import { listarMisPostulaciones, postular } from '../../api/postulaciones.ts'
import { obtenerMiPerfil } from '../../api/postulante.ts'
import { formatearUbicacion } from '../../api/ubigeo.ts'
import { textoError } from '../../api/client.ts'
import { useAuth } from '../../auth/AuthContext.tsx'
import Cargando from '../../components/Cargando.tsx'

export default function DetalleConvocatoria() {
    const id = Number(useParams().id)
    const { estado } = useAuth()
    const rol = estado.tipo === 'autenticado' ? estado.sesion.rol : null
    const [c, setC] = useState<Convocatoria | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [tieneCv, setTieneCv] = useState(false)
    const [postulado, setPostulado] = useState(false)
    const [enviando, setEnviando] = useState(false)
    const [aviso, setAviso] = useState<{ tipo: 'ok' | 'error'; texto: string } | null>(null)

    useEffect(() => {
        obtenerConvocatoria(id).then(setC).catch((e) => setError(textoError(e)))
    }, [id])

    useEffect(() => {
        if (rol !== 'POSTULANTE') return
        obtenerMiPerfil().then((p) => setTieneCv(p.tieneCv)).catch(() => setTieneCv(false))
        listarMisPostulaciones()
            .then((lista) => setPostulado(lista.some((p) => p.idConvocatoria === id)))
            .catch(() => undefined)
    }, [rol, id])

    const enviar = async () => {
        setEnviando(true)
        setAviso(null)
        try {
            await postular(id)
            setPostulado(true)
            setAviso({ tipo: 'ok', texto: 'Postulaste a esta convocatoria. La empresa ya puede ver tu CV.' })
        } catch (e) {
            setAviso({ tipo: 'error', texto: textoError(e) })
        } finally {
            setEnviando(false)
        }
    }

    const volver = rol === 'POSTULANTE' ? '/postulante' : '/convocatorias'

    if (error) return <div className="pagina"><div className="aviso error">{error}</div><Link to={volver} className="enlace">Volver a convocatorias</Link></div>
    if (!c) return <Cargando mensaje="Cargando convocatoria" />

    const accion = () => {
        if (rol === 'EMPRESA') return <p className="m">Las empresas no pueden postular.</p>
        if (rol !== 'POSTULANTE') {
            return (
                <>
                    <Link to="/login" state={{ from: { pathname: `/convocatorias/${id}` } }} className="b1 bloque">Inicia sesión para postular</Link>
                    <p className="m" style={{ marginTop: 8 }}>¿No tienes cuenta? <Link to="/registro/postulante" className="enlace">Regístrate</Link></p>
                </>
            )
        }
        if (postulado) return <p style={{ color: 'var(--ok)', fontWeight: 600 }}>Ya postulaste. Revisa la etapa en <Link to="/postulante/postulaciones" className="enlace">Mis postulaciones</Link>.</p>
        if (c.estado !== 'PUBLICADA') return <p className="m">Esta convocatoria ya no recibe postulaciones.</p>
        if (!tieneCv) return <Link to="/postulante/perfil" className="b2 bloque">Sube tu CV para postular</Link>
        return (
            <button type="button" className="b1 bloque" disabled={enviando} onClick={() => void enviar()}>
                {enviando ? 'Enviando...' : 'Postular con mi CV'}
            </button>
        )
    }

    return (
        <div className="pagina">
            <p className="migas"><Link to={volver}>Convocatorias</Link> / {c.puesto}</p>
            <div className="titulo">
                <div>
                    <h1>{c.puesto}</h1>
                    <p>{c.empresa.razonSocial} - {NOMBRE_TIPO[c.tipo]}</p>
                </div>
            </div>
            {aviso && <div className={`aviso ${aviso.tipo}`}>{aviso.texto}</div>}
            <div className="detalle-conv">
                <div className="caja n">
                    <h3>Descripción</h3>
                    <p className="texto">{c.descripcion}</p>
                    <h3>Requisitos</h3>
                    <p className="texto">{c.requisitosObligatorios}</p>
                </div>
                <div>
                    <div className="caja o">
                        <ul className="ficha">
                            <li><span>Lugar</span><span>{formatearUbicacion(c.ubicacion) || '-'}</span></li>
                            <li><span>Campamento</span><span>{c.campamento}</span></li>
                            <li><span>Turno</span><span>{c.turno}</span></li>
                            <li><span>Vacantes</span><span>{c.vacantes}</span></li>
                            {c.experienciaMinimaAnios !== null && <li><span>Experiencia</span><span>{c.experienciaMinimaAnios} años</span></li>}
                            {c.fechaInicioLabores && <li><span>Labores</span><span>{fecha(c.fechaInicioLabores)} al {fecha(c.fechaFinLabores)}</span></li>}
                            {c.fechaCierre && <li><span>Cierra</span><span>{fecha(c.fechaCierre)}</span></li>}
                        </ul>
                    </div>
                    <div className="caja">{accion()}</div>
                </div>
            </div>
        </div>
    )
}
