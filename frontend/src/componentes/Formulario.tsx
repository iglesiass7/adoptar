// Piezas de formulario: campo con etiqueta y error, casilla, selector de opciones y botón de enviar.
import { useState, type ReactNode } from 'react'

interface PropsCampo {
  etiqueta: string
  /** Mensaje de error que mandó el backend (o la validación de la pantalla) */
  error?: string
  /** Texto de ayuda abajo del input (se oculta si hay error) */
  ayuda?: ReactNode
  obligatorio?: boolean
  children: ReactNode
  className?: string
}

/** Envuelve un input/select/textarea con su etiqueta. El input va adentro del label, así no hace falta id. */
export function Campo({ etiqueta, error, ayuda, obligatorio, children, className = '' }: PropsCampo) {
  return (
    <div className={`campo ${error ? 'campo-con-error' : ''} ${className}`}>
      <label>
        <span className="etiqueta">
          {etiqueta}
          {obligatorio && (
            <span className="obligatorio" aria-hidden="true">
              {' '}
              *
            </span>
          )}
        </span>
        {children}
      </label>
      {error ? (
        <small className="error-campo">{error}</small>
      ) : (
        ayuda && <small className="ayuda">{ayuda}</small>
      )}
    </div>
  )
}

/** Como Campo, pero para un grupo de opciones (radios o casillas): usa fieldset + legend */
export function Grupo({
  etiqueta,
  error,
  obligatorio,
  children,
}: {
  etiqueta: string
  error?: string
  obligatorio?: boolean
  children: ReactNode
}) {
  return (
    <fieldset className={`campo grupo ${error ? 'campo-con-error' : ''}`}>
      <legend className="etiqueta">
        {etiqueta}
        {obligatorio && (
          <span className="obligatorio" aria-hidden="true">
            {' '}
            *
          </span>
        )}
      </legend>
      {children}
      {error && <small className="error-campo">{error}</small>}
    </fieldset>
  )
}

export function Casilla({
  etiqueta,
  marcada,
  alCambiar,
}: {
  etiqueta: string
  marcada: boolean
  alCambiar: (marcada: boolean) => void
}) {
  return (
    <label className="casilla">
      <input type="checkbox" checked={marcada} onChange={(e) => alCambiar(e.target.checked)} />
      {etiqueta}
    </label>
  )
}

/** Botones tipo "pestaña" para elegir una opción (Sí/No, adoptante/refugio, etc.) */
export function Opciones<T extends string>({
  nombre,
  opciones,
  valor,
  alCambiar,
}: {
  nombre: string
  opciones: { valor: T; texto: string }[]
  valor: T | ''
  alCambiar: (valor: T) => void
}) {
  return (
    <div className="opciones" role="radiogroup">
      {opciones.map((opcion) => (
        <label key={opcion.valor} className={`opcion ${valor === opcion.valor ? 'opcion-elegida' : ''}`}>
          <input
            type="radio"
            name={nombre}
            value={opcion.valor}
            checked={valor === opcion.valor}
            onChange={() => alCambiar(opcion.valor)}
          />
          {opcion.texto}
        </label>
      ))}
    </div>
  )
}

/** Botón de enviar que muestra "Guardando…" mientras espera la respuesta */
export function BotonEnviar({
  enviando,
  children,
  textoEnviando = 'Guardando…',
  deshabilitado,
}: {
  enviando: boolean
  children: ReactNode
  textoEnviando?: string
  deshabilitado?: boolean
}) {
  return (
    <button type="submit" className="boton" disabled={enviando || deshabilitado}>
      {enviando ? textoEnviando : children}
    </button>
  )
}

/**
 * Botón para acciones que no tienen vuelta atrás (dar de baja, rechazar, cancelar).
 * El primer clic pide confirmación en el mismo lugar, sin ventanas emergentes.
 */
export function BotonConfirmar({
  texto,
  pregunta = '¿Seguro?',
  confirmar = 'Sí',
  alConfirmar,
  peligro = false,
  deshabilitado = false,
  chico = false,
}: {
  texto: string
  pregunta?: string
  confirmar?: string
  alConfirmar: () => void
  peligro?: boolean
  deshabilitado?: boolean
  chico?: boolean
}) {
  const [preguntando, setPreguntando] = useState(false)
  const tamanio = chico ? ' boton-chico' : ''

  if (!preguntando) {
    return (
      <button
        type="button"
        className={`boton ${peligro ? 'boton-peligro-suave' : 'boton-secundario'}${tamanio}`}
        disabled={deshabilitado}
        onClick={() => setPreguntando(true)}
      >
        {texto}
      </button>
    )
  }
  return (
    <span className="confirmacion" role="group" aria-label={pregunta}>
      <span>{pregunta}</span>
      <button
        type="button"
        className={`boton ${peligro ? 'boton-peligro' : ''}${tamanio}`}
        disabled={deshabilitado}
        onClick={() => {
          setPreguntando(false)
          alConfirmar()
        }}
      >
        {confirmar}
      </button>
      <button type="button" className={`boton boton-texto${tamanio}`} onClick={() => setPreguntando(false)}>
        No
      </button>
    </span>
  )
}
