import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { cerrarConvocatoria, cierraPronto, fecha, listarMisConvocatorias, NOMBRE_TIPO, type Convocatoria } from '../../api/convocatorias.ts'
import { obtenerPerfilEmpresa, type PerfilEmpresa } from '../../api/empresa.ts'
import { textoError } from '../../api/client.ts'
import Cargando from '../../components/Cargando.tsx'
import { nombrePais } from '../../utils/documentos.ts'

export default function MisConvocatorias() {
    const [empresa, setEmpresa] = useState<PerfilEmpresa | null>(null)
    const [lista, setLista] = useState<Convocatoria[] | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [cerrando, setCerrando] = useState<number | null>(null)

    useEffect(() => {
        obtenerPerfilEmpresa().then(setEmpresa).catch(() => setEmpresa(null))
        listarMisConvocatorias().then(setLista).catch((e) => setError(textoError(e)))
    }, [])

    const cerrar = async (c: Convocatoria) => {
        if (!window.confirm(`¿Cerrar la convocatoria "${c.puesto}"? Ya no recibirá postulaciones.`)) return
        setCerrando(c.id)
        try {
            const cerrada = await cerrarConvocatoria(c.id)
            setLista((actual) => actual?.map((x) => (x.id === c.id ? cerrada : x)) ?? null)
        } catch (e) {
            setError(textoError(e))
        } finally {
            setCerrando(null)
        }
    }

    return (
        <div className="pagina">
            <div className="titulo">
                <div>
                    <h1>Mis convocatorias {lista && <span>({lista.length})</span>}</h1>
                    {empresa && (
                        <p>
                            {empresa.razonSocial} - {empresa.identificadorFiscal} - {nombrePais(empresa.pais)}
                            {empresa.sectorMinero ? ` - ${empresa.sectorMinero}` : ''}
                        </p>
                    )}
                </div>
                <Link to="/empresa/publicar" className="b1">Publicar convocatoria</Link>
            </div>
            {error && <div className="aviso error">{error}</div>}
            {lista === null && !error ? (
                <Cargando mensaje="Cargando convocatorias" />
            ) : lista?.length === 0 ? (
                <div className="vacio">Aún no publicas convocatorias. <Link to="/empresa/publicar" className="enlace">Publica la primera</Link></div>
            ) : lista && (
                <div className="tabla-movil">
                    <table className="tabla">
                        <thead>
                        <tr><th style={{ width: '34%' }}>Puesto</th><th>Tipo</th><th>Estado</th><th>Postulantes</th><th>Cierra</th><th></th></tr>
                        </thead>
                        <tbody>
                        {lista.map((c) => (
                            <tr key={c.id} className={c.estado === 'CERRADA' ? 'atenuada' : ''}>
                                <td>
                                    <Link to={`/empresa/convocatorias/${c.id}`} className="enlace-azul">{c.puesto}</Link>
                                    <div className="m">{c.campamento} - {c.turno} - {c.vacantes} {c.vacantes === 1 ? 'vacante' : 'vacantes'}</div>
                                </td>
                                <td className="m">{NOMBRE_TIPO[c.tipo]}</td>
                                <td><span className={`estado-conv ${c.estado === 'CERRADA' ? 'cerrada' : ''}`}>{c.estado === 'PUBLICADA' ? 'Publicada' : 'Cerrada'}</span></td>
                                <td><Link to={`/empresa/convocatorias/${c.id}`} className="enlace">{c.totalPostulaciones ?? 0}</Link></td>
                                <td className={c.estado === 'PUBLICADA' && cierraPronto(c.fechaCierre) ? 'cierra-pronto' : ''}>{fecha(c.fechaCierre) || '-'}</td>
                                <td style={{ textAlign: 'right' }}>
                                    {c.estado === 'PUBLICADA' && (
                                        <button type="button" className="b3 chico" disabled={cerrando === c.id} onClick={() => void cerrar(c)}>
                                            Cerrar
                                        </button>
                                    )}
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    )
}
