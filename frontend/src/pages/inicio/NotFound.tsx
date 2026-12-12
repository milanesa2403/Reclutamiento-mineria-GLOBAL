import { Link } from 'react-router-dom'

export default function NotFound() {
    return (
        <div className="no-encontrada">
            <h1>404</h1>
            <p>La página que buscas no existe.</p>
            <Link to="/" className="b1">Volver al inicio</Link>
        </div>
    )
}
