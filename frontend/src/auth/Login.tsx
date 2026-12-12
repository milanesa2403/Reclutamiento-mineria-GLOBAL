import { useState } from 'react'
import { Link, Navigate, useLocation } from 'react-router-dom'
import { destinoPara, useAuth } from './AuthContext'
import { RUTA_COMPLETAR_REGISTRO } from './session'
import FormularioLogin from './FormularioLogin'

export default function Login() {
    const [cargando, setCargando] = useState(false)
    const location = useLocation()
    const { estado } = useAuth()
    const parametros = new URLSearchParams(location.search)
    const rutaPedida = (location.state as { from?: { pathname?: string } } | null)?.from?.pathname

    if (estado.tipo === 'autenticado' && !cargando) return <Navigate to={destinoPara(estado.sesion, rutaPedida)} replace />
    if (estado.tipo === 'sinRegistro' && !cargando) return <Navigate to={RUTA_COMPLETAR_REGISTRO} replace />

    return (
        <div className="formulario-centro">
            <h1>Iniciar sesión</h1>
            <p className="intro">Ingresa con tu cuenta de postulante o de empresa.</p>
            {parametros.get('verificada') === 'true' && (
                <div className="aviso ok" role="status">Tu correo fue verificado. Ya puedes iniciar sesión.</div>
            )}
            {parametros.get('expired') === 'true' && (
                <div className="aviso atencion">Tu sesión expiró. Vuelve a ingresar.</div>
            )}
            <div className="caja o">
                <FormularioLogin rutaPedida={rutaPedida} alCambiarCarga={setCargando} />
            </div>
            <p className="otros">¿No tienes cuenta? <Link to="/registro/postulante">Postulante</Link> - <Link to="/registro/empresa">Empresa</Link></p>
        </div>
    )
}
