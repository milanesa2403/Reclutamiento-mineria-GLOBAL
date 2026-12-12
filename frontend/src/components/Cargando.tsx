interface Props {
    mensaje?: string
    tipo?: string
    variante?: 'pagina' | 'pantalla' | 'inline'
}

export default function Cargando({ mensaje = 'Cargando', variante = 'pagina' }: Props) {
    return (
        <div className={`cargando ${variante === 'pantalla' ? 'pantalla' : ''}`} role="status" aria-live="polite">
            <p><i aria-hidden="true" />{mensaje}...</p>
        </div>
    )
}
