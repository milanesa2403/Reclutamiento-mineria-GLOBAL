import { useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import { Menu, X } from 'lucide-react'
import { homeFor, type Rol } from '../auth/session'
import { useAuth } from '../auth/AuthContext'

const MENU: Record<Rol | 'PUBLICO', [string, string, string[]][]> = {
    PUBLICO: [['/convocatorias', 'Convocatorias', ['/convocatorias']]],
    POSTULANTE: [
        ['/postulante', 'Convocatorias', ['/convocatorias']],
        ['/postulante/postulaciones', 'Mis postulaciones', []],
        ['/postulante/perfil', 'Mi perfil y CV', []],
    ],
    EMPRESA: [
        ['/empresa', 'Mis convocatorias', ['/empresa/convocatorias']],
        ['/empresa/publicar', 'Publicar convocatoria', []],
    ],
}

export default function Layout() {
    const [abierto, setAbierto] = useState(false)
    const { pathname } = useLocation()
    const { estado, cerrarSesion } = useAuth()
    const sesion = estado.tipo === 'autenticado' ? estado.sesion : null
    const enlaces = MENU[sesion?.rol ?? 'PUBLICO']

    const activo = (ruta: string, extras: string[]) =>
        pathname === ruta || extras.some((p) => pathname.startsWith(p))

    const navegacion = enlaces.map(([ruta, texto, extras]) => (
        <NavLink key={ruta} to={ruta} end className={() => (activo(ruta, extras) ? 'activo' : '')}
                 onClick={() => setAbierto(false)}>
            {texto}
        </NavLink>
    ))

    return (
        <div className="sitio">
            <header className="cabecera">
                <div className="ancho">
                    <Link to={sesion ? homeFor(sesion.rol) : '/'} className="logo">
                        <img src="/images/mintra-logo.png" alt="MINTRA" />
                    </Link>
                    <nav className="menu">{navegacion}</nav>
                    <div className="derecha">
                        {sesion ? (
                            <>
                                <span>{sesion.nombre}</span>
                                <button type="button" className="salir" onClick={() => cerrarSesion()}>Salir</button>
                            </>
                        ) : (
                            <>
                                <Link to="/login" className="b2">Iniciar sesión</Link>
                                <Link to="/registro" className="b1">Crear cuenta</Link>
                            </>
                        )}
                    </div>
                    <button type="button" className="boton-menu" onClick={() => setAbierto(!abierto)} aria-label="Abrir menú">
                        {abierto ? <X size={22} /> : <Menu size={22} />}
                    </button>
                </div>
                {abierto && (
                    <div className="menu-movil">
                        {navegacion}
                        {sesion ? (
                            <button type="button" onClick={() => cerrarSesion()}>Salir</button>
                        ) : (
                            <>
                                <Link to="/login" onClick={() => setAbierto(false)}>Iniciar sesión</Link>
                                <Link to="/registro" onClick={() => setAbierto(false)}>Crear cuenta</Link>
                            </>
                        )}
                    </div>
                )}
            </header>
            <main>
                <Outlet />
            </main>
            <footer className="pie">MINTRA - Talento que mueve la industria</footer>
        </div>
    )
}
