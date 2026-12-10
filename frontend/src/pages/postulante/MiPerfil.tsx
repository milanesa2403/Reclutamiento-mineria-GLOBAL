import { useEffect, useRef, useState, type ChangeEvent, type FormEvent } from 'react'
import {
    actualizarMiPerfil,
    MAX_BYTES_CV,
    obtenerMiPerfil,
    subirCv,
    urlMiCv,
    type PerfilPostulante,
} from '../../api/postulante.ts'
import { errorFormulario, textoError } from '../../api/client.ts'
import Cargando from '../../components/Cargando.tsx'
import { documentoLegible, nombrePais } from '../../utils/documentos.ts'

type Aviso = { tipo: 'ok' | 'error'; texto: string } | null

export default function MiPerfil() {
    const [perfil, setPerfil] = useState<PerfilPostulante | null>(null)
    const [error, setError] = useState<string | null>(null)
    const [form, setForm] = useState({ telefono: '', direccion: '', resumenProfesional: '' })
    const [avisoDatos, setAvisoDatos] = useState<Aviso>(null)
    const [avisoCv, setAvisoCv] = useState<Aviso>(null)
    const [guardando, setGuardando] = useState(false)
    const [subiendo, setSubiendo] = useState(false)
    const archivoRef = useRef<HTMLInputElement>(null)

    const cargar = (p: PerfilPostulante) => {
        setPerfil(p)
        setForm({ telefono: p.telefono ?? '', direccion: p.direccion ?? '', resumenProfesional: p.resumenProfesional ?? '' })
    }

    useEffect(() => {
        obtenerMiPerfil().then(cargar).catch((e) => setError(textoError(e)))
    }, [])

    const guardar = async (e: FormEvent) => {
        e.preventDefault()
        setGuardando(true)
        setAvisoDatos(null)
        try {
            cargar(await actualizarMiPerfil({
                telefono: form.telefono.trim(),
                direccion: form.direccion.trim() || null,
                resumenProfesional: form.resumenProfesional.trim() || null,
            }))
            setAvisoDatos({ tipo: 'ok', texto: 'Datos guardados.' })
        } catch (err) {
            setAvisoDatos({ tipo: 'error', texto: errorFormulario(err) })
        } finally {
            setGuardando(false)
        }
    }

    const elegirCv = async (e: ChangeEvent<HTMLInputElement>) => {
        const archivo = e.target.files?.[0]
        e.target.value = ''
        if (!archivo) return
        if (archivo.type !== 'application/pdf' && !archivo.name.toLowerCase().endsWith('.pdf')) {
            setAvisoCv({ tipo: 'error', texto: 'El CV debe ser un archivo PDF.' })
            return
        }
        if (archivo.size > MAX_BYTES_CV) {
            setAvisoCv({ tipo: 'error', texto: 'El CV no puede pesar más de 5 MB.' })
            return
        }
        setSubiendo(true)
        setAvisoCv(null)
        try {
            cargar(await subirCv(archivo))
            setAvisoCv({ tipo: 'ok', texto: 'CV subido. Ya puedes postular a las convocatorias.' })
        } catch (err) {
            setAvisoCv({ tipo: 'error', texto: textoError(err) })
        } finally {
            setSubiendo(false)
        }
    }

    const verCv = async () => {
        try {
            window.open((await urlMiCv()).url, '_blank', 'noopener')
        } catch (err) {
            setAvisoCv({ tipo: 'error', texto: textoError(err) })
        }
    }

    if (error) return <div className="pagina"><div className="aviso error">{error}</div></div>
    if (!perfil) return <Cargando mensaje="Cargando tu perfil" />

    return (
        <div className="pagina">
            <div className="titulo">
                <div>
                    <h1>{perfil.nombres} {perfil.apellidos}</h1>
                    <p>{perfil.correo} - {documentoLegible(perfil.pais, perfil.tipoDocumento, perfil.dni)} - {nombrePais(perfil.pais)}</p>
                </div>
            </div>
            <div className="perfil-grid">
                <div>
                    <section className="caja o">
                        <h2>Mi CV</h2>
                        <div className={`archivo ${perfil.tieneCv ? '' : 'sin'}`}>
                            <div className="pdf">PDF</div>
                            <div>
                                <b>{perfil.tieneCv ? 'CV cargado' : 'Aún no subes tu CV'}</b>
                                <div className="m">{perfil.tieneCv ? 'La empresa lo ve cuando postulas.' : 'Lo necesitas para postular.'}</div>
                            </div>
                        </div>
                        <div className="acciones">
                            {perfil.tieneCv && <button type="button" className="b3" onClick={() => void verCv()}>Ver CV</button>}
                            <button type="button" className={perfil.tieneCv ? 'b2' : 'b1'} disabled={subiendo}
                                    onClick={() => archivoRef.current?.click()}>
                                {subiendo ? 'Subiendo...' : perfil.tieneCv ? 'Reemplazar' : 'Subir CV'}
                            </button>
                        </div>
                        <p className="m" style={{ marginTop: 12 }}>Solo PDF, hasta 5 MB.</p>
                        <input ref={archivoRef} type="file" accept=".pdf,application/pdf" hidden onChange={(e) => void elegirCv(e)} />
                        {avisoCv && <div className={`aviso ${avisoCv.tipo}`} style={{ marginTop: 12, marginBottom: 0 }}>{avisoCv.texto}</div>}
                    </section>
                    <section className="caja suave">
                        <h2 style={{ fontSize: 15 }}>Para postular</h2>
                        <p className="m" style={{ lineHeight: 1.6 }}>
                            Con tu CV subido ya puedes postular a cualquier convocatoria abierta. La empresa lo revisa desde su panel.
                        </p>
                    </section>
                </div>
                <form className="caja n" onSubmit={(e) => void guardar(e)}>
                    <h2>Datos de contacto</h2>
                    <div className="g2">
                        <div className="campo">
                            <label htmlFor="telefono">Teléfono</label>
                            <input id="telefono" value={form.telefono} required maxLength={20}
                                   onChange={(e) => setForm({ ...form, telefono: e.target.value })} />
                        </div>
                        <div className="campo">
                            <label htmlFor="direccion">Dirección</label>
                            <input id="direccion" value={form.direccion} maxLength={255}
                                   onChange={(e) => setForm({ ...form, direccion: e.target.value })} />
                        </div>
                    </div>
                    <div className="campo">
                        <label htmlFor="resumen">Resumen profesional</label>
                        <textarea id="resumen" rows={6} maxLength={2000} value={form.resumenProfesional}
                                  placeholder="Tu experiencia en minería en pocas líneas"
                                  onChange={(e) => setForm({ ...form, resumenProfesional: e.target.value })} />
                    </div>
                    {avisoDatos && <div className={`aviso ${avisoDatos.tipo}`}>{avisoDatos.texto}</div>}
                    <div style={{ textAlign: 'right' }}>
                        <button type="submit" className="b1" disabled={guardando}>
                            {guardando ? 'Guardando...' : 'Guardar cambios'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}
