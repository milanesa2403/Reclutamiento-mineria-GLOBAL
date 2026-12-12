import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from './AuthContext';
import { homeFor, RUTA_COMPLETAR_REGISTRO, type Rol } from './session';
import Cargando from '../components/Cargando';

interface ProtectedRouteProps {
  children: React.ReactNode;
  allowedRoles?: Rol[];
}

export const ProtectedRoute: React.FC<ProtectedRouteProps> = ({ children, allowedRoles }) => {
  const location = useLocation();
  const { estado } = useAuth();

  if (estado.tipo === 'cargando') {
    return <Cargando tipo="montana" variante="pantalla" mensaje="Validando sesión" />;
  }

  if (estado.tipo === 'error') {
    return <ErrorDeSesion mensaje={estado.mensaje} />;
  }

  if (estado.tipo === 'anonimo') {
    if (estado.destino && estado.desde === location.pathname) return <Navigate to={estado.destino} replace />;
    return <Navigate to={estado.expirada ? '/login?expired=true' : '/login'} state={{ from: location }} replace />;
  }

  if (estado.tipo === 'sinRegistro') {
    return <Navigate to={RUTA_COMPLETAR_REGISTRO} replace />;
  }

  if (allowedRoles && !allowedRoles.includes(estado.sesion.rol)) {
    return <Navigate to={homeFor(estado.sesion.rol)} replace />;
  }

  return <>{children}</>;
};

function ErrorDeSesion({ mensaje }: { mensaje: string }) {
  const { cerrarSesion, refrescar } = useAuth();
  return (
      <div className="pagina angosta">
        <div className="aviso error" role="alert">No pudimos cargar los datos de tu cuenta: {mensaje}</div>
        <div className="acciones">
          <button type="button" className="b1" onClick={() => void refrescar()}>Reintentar</button>
          <button type="button" className="b3" onClick={() => cerrarSesion('/login')}>Cerrar sesión</button>
        </div>
      </div>
  );
}

export default ProtectedRoute;
