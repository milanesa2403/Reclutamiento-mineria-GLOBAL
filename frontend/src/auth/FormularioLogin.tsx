import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { Eye, EyeOff } from 'lucide-react'
import { useAuth } from './AuthContext'
import { iniciarSesionCognito, mensajeCognito } from './cognito'

interface Props {
    rutaPedida?: string
    compacto?: boolean
    alCambiarCarga?: (cargando: boolean) => void
}

export default function FormularioLogin({ rutaPedida, compacto = false, alCambiarCarga }: Props) {
    const [correo, setCorreo] = useState('')
    const [password, setPassword] = useState('')
    const [ver, setVer] = useState(false)
    const [cargando, setCargando] = useState(false)
    const [error, setError] = useState<string | null>(null)
    const navigate = useNavigate()
    const { iniciarSesion } = useAuth()

    const marcar = (valor: boolean) => {
        setCargando(valor)
        alCambiarCarga?.(valor)
    }

    const enviar = async (e: FormEvent) => {
        e.preventDefault()
        setError(null)
        if (!correo.trim() || !password) {
            setError('Ingresa tu correo y tu contraseña.')
            return
        }
        marcar(true)
        try {
            await iniciarSesionCognito(correo, password)
            navigate(await iniciarSesion(rutaPedida), { replace: true })
        } catch (err) {
            const codigo = (err as { code?: string })?.code
            if (codigo === 'UserNotConfirmedException') {
                navigate(`/registro/verificar?correo=${encodeURIComponent(correo.trim())}`)
                return
            }
            setError(codigo ? mensajeCognito(err) : err instanceof Error ? err.message : mensajeCognito(err))
        } finally {
            marcar(false)
        }
    }

    return (
        <form onSubmit={(e) => void enviar(e)} noValidate>
            {error && <div className="aviso error" role="alert">{error}</div>}
            <div className="campo">
                <label htmlFor={compacto ? 'correo-inicio' : 'correo'}>Correo electrónico</label>
                <input id={compacto ? 'correo-inicio' : 'correo'} type="email" autoComplete="email" value={correo}
                       placeholder={compacto ? 'Correo' : 'tu@correo.com'} onChange={(e) => setCorreo(e.target.value)} />
            </div>
            <div className="campo">
                <label htmlFor={compacto ? 'password-inicio' : 'password'}>Contraseña</label>
                <div className="con-ojo">
                    <input id={compacto ? 'password-inicio' : 'password'} type={ver ? 'text' : 'password'}
                           autoComplete="current-password" value={password}
                           placeholder={compacto ? 'Contraseña' : ''} onChange={(e) => setPassword(e.target.value)} />
                    <button type="button" onClick={() => setVer(!ver)} aria-label="Mostrar u ocultar contraseña">
                        {ver ? <EyeOff size={17} /> : <Eye size={17} />}
                    </button>
                </div>
            </div>
            <Link to="/recuperar-password" className="olvide">¿Olvidaste tu contraseña?</Link>
            <button type="submit" className="b1 bloque" disabled={cargando}>
                {cargando ? 'Ingresando...' : 'Ingresar'}
            </button>
        </form>
    )
}
