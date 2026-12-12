import { useState, type FormEvent } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { mensajeCognito, registrarCuenta } from './cognito.ts'
import { problemaPassword, REGLA_PASSWORD } from './password.ts'

export type TipoCuenta = 'postulante' | 'empresa'

export const CLAVE_TIPO_CUENTA = 'mintra.tipoCuenta'

const TEXTOS: Record<TipoCuenta, { detalle: string; correo: string }> = {
  postulante: {
    detalle: 'Crea tu acceso. Después de verificar tu correo completas tus datos y subes tu CV.',
    correo: 'Correo electrónico',
  },
  empresa: {
    detalle: 'Crea el acceso de la empresa. Después de verificar el correo registras la empresa y ya puedes publicar.',
    correo: 'Correo electrónico corporativo',
  },
}

export default function CrearCuenta({ tipo }: { tipo: TipoCuenta }) {
  const navigate = useNavigate()
  const [correo, setCorreo] = useState('')
  const [password, setPassword] = useState('')
  const [confirmacion, setConfirmacion] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [enviando, setEnviando] = useState(false)
  const textos = TEXTOS[tipo]

  async function enviar(e: FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError(null)
    const limpio = correo.trim().toLowerCase()
    if (limpio.length > 150 || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(limpio)) {
      setError('Ingresa un correo válido, por ejemplo nombre@dominio.com.')
      return
    }
    const problema = problemaPassword(password)
    if (problema) {
      setError(problema)
      return
    }
    if (password !== confirmacion) {
      setError('Las contraseñas no coinciden.')
      return
    }
    setEnviando(true)
    try {
      await registrarCuenta(limpio, password)
      localStorage.setItem(CLAVE_TIPO_CUENTA, tipo)
      navigate(`/registro/verificar?correo=${encodeURIComponent(limpio)}`)
    } catch (err) {
      setError(mensajeCognito(err))
    } finally {
      setEnviando(false)
    }
  }

  return (
      <div className="formulario-centro">
        <h1>Crear cuenta</h1>
        <p className="intro">{textos.detalle}</p>
        <div className="pestanas" role="tablist">
          <button type="button" role="tab" aria-selected={tipo === 'postulante'} className={tipo === 'postulante' ? 'activo' : ''}
                  onClick={() => navigate('/registro/postulante', { replace: true })}>Postulante</button>
          <button type="button" role="tab" aria-selected={tipo === 'empresa'} className={tipo === 'empresa' ? 'activo' : ''}
                  onClick={() => navigate('/registro/empresa', { replace: true })}>Empresa</button>
        </div>
        <div className="caja o">
          {error && <div className="aviso error" role="alert">{error}</div>}
          <form onSubmit={enviar} noValidate>
            <div className="campo">
              <label htmlFor="correo">{textos.correo}</label>
              <input id="correo" type="email" autoComplete="email" maxLength={150} value={correo}
                     onChange={(e) => setCorreo(e.target.value)} required />
            </div>
            <div className="campo">
              <label htmlFor="password">Contraseña</label>
              <input id="password" type="password" autoComplete="new-password" maxLength={256} value={password}
                     onChange={(e) => setPassword(e.target.value)} aria-describedby="password-ayuda" required />
              <p id="password-ayuda" className="ayuda">{REGLA_PASSWORD}</p>
            </div>
            <div className="campo">
              <label htmlFor="confirmacion">Repite la contraseña</label>
              <input id="confirmacion" type="password" autoComplete="new-password" maxLength={256} value={confirmacion}
                     onChange={(e) => setConfirmacion(e.target.value)} required />
            </div>
            <button type="submit" className="b1 bloque" disabled={enviando}>
              {enviando ? 'Creando cuenta...' : 'Crear cuenta'}
            </button>
          </form>
        </div>
        <p className="otros">¿Ya tienes cuenta? <Link to="/login">Inicia sesión</Link></p>
      </div>
  )
}
