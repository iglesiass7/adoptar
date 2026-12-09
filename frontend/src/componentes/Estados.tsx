// Piezas para los estados de una pantalla: cargando, error, vacío y avisos.
import type { ReactNode } from 'react'
import { Link } from 'react-router'
import type { ErrorApi } from '../api/cliente'
import { Huella, IconoVolver } from './Iconos'

export function Cargando({ texto = 'Cargando…' }: { texto?: string }) {
  return (
    <div className="cargando" role="status">
      <span className="ruedita" aria-hidden="true" />
      {texto}
    </div>
  )
}

type TipoAviso = 'info' | 'ok' | 'error' | 'aviso'

export function Aviso({ tipo = 'info', titulo, children }: { tipo?: TipoAviso; titulo?: string; children?: ReactNode }) {
  return (
    <div className={`aviso aviso-${tipo}`} role={tipo === 'error' ? 'alert' : 'status'}>
      {titulo && <strong className="aviso-titulo">{titulo}</strong>}
      {children && <div>{children}</div>}
    </div>
  )
}

export function MensajeError({ error, reintentar }: { error: ErrorApi | null; reintentar?: () => void }) {
  if (!error) return null
  return (
    <Aviso tipo="error">
      <p>{error.message}</p>
      {reintentar && (
        <button type="button" className="boton boton-secundario boton-chico" onClick={reintentar}>
          Reintentar
        </button>
      )}
    </Aviso>
  )
}

export function Vacio({ titulo, children }: { titulo: string; children?: ReactNode }) {
  return (
    <div className="vacio">
      <Huella tamanio={44} className="vacio-huella" />
      <p className="vacio-titulo">{titulo}</p>
      {children}
    </div>
  )
}

/** Enlace "← Volver a …" arriba de las pantallas de detalle */
export function Volver({ a, texto }: { a: string; texto: string }) {
  return (
    <Link to={a} className="volver">
      <IconoVolver tamanio={18} />
      {texto}
    </Link>
  )
}

/** Título de la pantalla con lugar para botones a la derecha */
export function TituloPagina({ titulo, bajada, children }: { titulo: ReactNode; bajada?: ReactNode; children?: ReactNode }) {
  return (
    <header className="titulo-pagina">
      <div>
        <h1>{titulo}</h1>
        {bajada && <p className="bajada">{bajada}</p>}
      </div>
      {children && <div className="titulo-acciones">{children}</div>}
    </header>
  )
}
