import { Link } from 'react-router-dom'
import FormularioLogin from '../../auth/FormularioLogin'

const PROBLEMAS: [string, string][] = [
    ['CV por todos lados', 'Llegan por correo, WhatsApp y redes, y es difícil seguirlos.'],
    ['Puestos que tardan en cubrirse', 'Técnicos y operarios no se enteran a tiempo de las vacantes.'],
    ['Sin un lugar común', 'Ofertas y postulantes quedan en hojas de cálculo y correos sueltos.'],
]

export default function Landing() {
    return (
        <>
            <section className="portada">
                <div className="ancho">
                    <div>
                        <h1>Conectamos empresas del sector minero con el talento que necesitan</h1>
                        <p>Convocatorias para paradas de planta y puestos de planilla en operaciones mineras.</p>
                        <Link to="/registro/empresa" className="b4">Registrar mi empresa</Link>
                    </div>
                    <div className="caja-login">
                        <h2>Inicia sesión</h2>
                        <FormularioLogin compacto />
                        <span className="pie-login">
                            ¿No tienes cuenta? <Link to="/registro/postulante">Postulante</Link> - <Link to="/registro/empresa">Empresa</Link>
                        </span>
                    </div>
                </div>
            </section>

            <section id="nosotros" className="seccion">
                <div className="ancho">
                    <div className="cab">
                        <span className="ceja">Acerca de la plataforma</span>
                        <h2>¿Qué es MINTRA?</h2>
                        <p>
                            Una bolsa de trabajo para el sector minero: las empresas publican sus convocatorias y reciben
                            las postulaciones con el CV de cada persona en un solo lugar.
                        </p>
                    </div>
                    <div className="problema">
                        <img src="/images/contractors-field.jpg" alt="Equipo minero revisando planos en campo" />
                        <div className="tx">
                            <h3>¿Qué problema resolvemos?</h3>
                            {PROBLEMAS.map(([titulo, texto], i) => (
                                <div className="it" key={titulo}>
                                    <div className="num">{i + 1}</div>
                                    <div><b>{titulo}</b><span>{texto}</span></div>
                                </div>
                            ))}
                        </div>
                    </div>
                    <div className="dos-cajas">
                        <div className="caja n">
                            <span className="ceja-c">PARA EMPRESAS</span>
                            <h3>Publica y revisa postulantes</h3>
                            <ul>
                                <li>Publica convocatorias al registrarte.</li>
                                <li>Revisa a los postulantes y su CV.</li>
                                <li>Indica en qué etapa está cada uno.</li>
                            </ul>
                        </div>
                        <div className="caja o">
                            <span className="ceja-c">PARA POSTULANTES</span>
                            <h3>Postula con tu CV</h3>
                            <ul>
                                <li>Revisa las convocatorias abiertas.</li>
                                <li>Sube tu CV en PDF y postula.</li>
                                <li>Sigue el estado de tus postulaciones.</li>
                            </ul>
                        </div>
                    </div>
                </div>
            </section>

            <section id="trabajos" className="seccion banda">
                <div className="ancho">
                    <div className="cab">
                        <span className="ceja">Modalidades</span>
                        <h2>Tipos de convocatoria</h2>
                    </div>
                    <div className="tipos">
                        <Link to="/convocatorias?tipo=PARADA_PLANTA" className="tipo">
                            <img src="/images/plant-maintenance.jpg" alt="Mantenimiento en parada de planta" />
                            <div>
                                <span className="marca">CORTA DURACIÓN</span>
                                <h3>Paradas de planta</h3>
                                <p>Trabajos de pocos días para mantenimiento de molinos, chancado, fajas y montaje.</p>
                                <span className="enlace">Ver convocatorias →</span>
                            </div>
                        </Link>
                        <Link to="/convocatorias?tipo=PLANILLA_COMPLETA" className="tipo">
                            <img src="/images/fulltime-career.jpg" alt="Personal junto a camión minero" />
                            <div>
                                <span className="marca gris">TIEMPO COMPLETO</span>
                                <h3>Planilla completa</h3>
                                <p>Puestos estables en tajo abierto, mina subterránea o planta concentradora.</p>
                                <span className="enlace">Ver convocatorias →</span>
                            </div>
                        </Link>
                    </div>
                </div>
            </section>
        </>
    )
}
