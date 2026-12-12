import React, { useEffect } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';

import Layout from './components/Layout';
import ProtectedRoute from './auth/ProtectedRoute';
import { destinoPara, useAuth } from './auth/AuthContext';
import { RUTA_COMPLETAR_REGISTRO, type Rol } from './auth/session';
import Cargando from './components/Cargando';

import Landing from './pages/inicio/Landing';
import NotFound from './pages/inicio/NotFound';
import Login from './auth/Login';
import CrearCuenta from './auth/CrearCuenta';
import VerificarEmail from './auth/VerificarEmail';
import RecuperarPassword from './auth/RecuperarPassword';
import CompletarRegistro from './pages/registro/CompletarRegistro';
import Convocatorias from './pages/convocatorias/Convocatorias';
import DetalleConvocatoria from './pages/convocatorias/DetalleConvocatoria';
import MiPerfil from './pages/postulante/MiPerfil';
import MisPostulaciones from './pages/postulante/MisPostulaciones';
import MisConvocatorias from './pages/empresa/MisConvocatorias';
import PublicarConvocatoria from './pages/empresa/PublicarConvocatoria';
import Postulantes from './pages/empresa/Postulantes';

const Inicio: React.FC = () => {
    const { estado } = useAuth();
    if (estado.tipo === 'cargando') return <Cargando tipo="montana" variante="pantalla" mensaje="Validando sesión" />;
    if (estado.tipo === 'sinRegistro') return <Navigate to={RUTA_COMPLETAR_REGISTRO} replace />;
    if (estado.tipo === 'autenticado') return <Navigate to={destinoPara(estado.sesion)} replace />;
    return <Landing />;
};

const publicas: [string, React.ReactNode][] = [
    ['/', <Inicio />],
    ['/login', <Login />],
    ['/registro', <CrearCuenta tipo="postulante" />],
    ['/registro/empresa', <CrearCuenta tipo="empresa" />],
    ['/registro/postulante', <CrearCuenta tipo="postulante" />],
    ['/registro/verificar', <VerificarEmail />],
    [RUTA_COMPLETAR_REGISTRO, <CompletarRegistro />],
    ['/recuperar-password', <RecuperarPassword />],
    ['/convocatorias', <Convocatorias />],
    ['/convocatorias/:id', <DetalleConvocatoria />],
];

const privadas: [string, Rol, React.ReactNode][] = [
    ['/postulante', 'POSTULANTE', <Convocatorias postulante />],
    ['/postulante/postulaciones', 'POSTULANTE', <MisPostulaciones />],
    ['/postulante/perfil', 'POSTULANTE', <MiPerfil />],
    ['/empresa', 'EMPRESA', <MisConvocatorias />],
    ['/empresa/publicar', 'EMPRESA', <PublicarConvocatoria />],
    ['/empresa/convocatorias/:id', 'EMPRESA', <Postulantes />],
];

export const App: React.FC = () => {
    const { pathname, hash } = useLocation();

    useEffect(() => {
        if (hash) {
            setTimeout(() => document.getElementById(hash.slice(1))?.scrollIntoView({ behavior: 'smooth' }), 50);
        } else {
            window.scrollTo({ top: 0 });
        }
    }, [pathname, hash]);

    return (
        <Routes>
            <Route element={<Layout />}>
                {publicas.map(([ruta, pagina]) => <Route key={ruta} path={ruta} element={pagina} />)}
                {privadas.map(([ruta, rol, pagina]) => (
                    <Route key={ruta} path={ruta} element={<ProtectedRoute allowedRoles={[rol]}>{pagina}</ProtectedRoute>} />
                ))}
                <Route path="*" element={<NotFound />} />
            </Route>
        </Routes>
    );
};

export default App;
