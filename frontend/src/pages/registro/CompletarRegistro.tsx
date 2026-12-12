import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useAuth } from '../../auth/AuthContext.tsx'
import { CLAVE_TIPO_CUENTA, type TipoCuenta } from '../../auth/CrearCuenta.tsx'
import Cargando from '../../components/Cargando.tsx'
import RegistroEmpresa from './RegistroEmpresa.tsx'
import RegistroPostulante from './RegistroPostulante.tsx'

function tipoGuardado(): TipoCuenta {
  return localStorage.getItem(CLAVE_TIPO_CUENTA) === 'empresa' ? 'empresa' : 'postulante'
}

export default function CompletarRegistro() {
  const { estado, iniciarSesion, cerrarSesion } = useAuth()
  const navigate = useNavigate()
  const [tipo, setTipo] = useState<TipoCuenta>(tipoGuardado)

  if (estado.tipo === 'cargando') return <Cargando tipo="montana" variante="pantalla" mensaje="Validando sesión" />
  if (estado.tipo === 'anonimo') return <Navigate to="/login" replace />
  if (estado.tipo === 'autenticado') return <Navigate to="/" replace />
  if (estado.tipo === 'error') {
    return (
        <div className="pagina angosta">
          <div className="aviso error" role="alert">{estado.mensaje}</div>
        </div>
    )
  }

  const alRegistrar = async () => {
    localStorage.removeItem(CLAVE_TIPO_CUENTA)
    navigate(await iniciarSesion(), { replace: true })
  }

  return (
      <div className="formulario-centro ancho-form">
        <h1>{tipo === 'empresa' ? 'Registra tu empresa' : 'Completa tus datos'}</h1>
        <p className="intro">
          Sesión iniciada como <strong>{estado.correo}</strong>.{' '}
          {tipo === 'empresa' ? 'Al terminar ya podrás publicar convocatorias.' : 'Luego subirás tu CV en PDF para postular.'}
        </p>
        <div className="pestanas" role="tablist">
          <button type="button" role="tab" aria-selected={tipo === 'postulante'} className={tipo === 'postulante' ? 'activo' : ''}
                  onClick={() => setTipo('postulante')}>Soy postulante</button>
          <button type="button" role="tab" aria-selected={tipo === 'empresa'} className={tipo === 'empresa' ? 'activo' : ''}
                  onClick={() => setTipo('empresa')}>Soy empresa</button>
        </div>
        <div className="caja o">
          {tipo === 'empresa'
              ? <RegistroEmpresa alRegistrar={alRegistrar} />
              : <RegistroPostulante alRegistrar={alRegistrar} />}
        </div>
        <p className="otros"><button type="button" onClick={() => cerrarSesion('/')}>Cerrar sesión</button></p>
      </div>
  )
}
