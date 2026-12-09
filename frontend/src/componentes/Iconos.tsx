// Íconos SVG chicos. Heredan el color del texto (currentColor) y no se leen en voz alta.
import type { ReactNode } from 'react'

interface PropsIcono {
  tamanio?: number
}

function Icono({ tamanio = 20, children }: PropsIcono & { children: ReactNode }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={tamanio}
      height={tamanio}
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      className="icono"
    >
      {children}
    </svg>
  )
}

/** La huella del logo */
export function Huella({ tamanio = 28, className = 'huella' }: PropsIcono & { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 64 64" width={tamanio} height={tamanio} aria-hidden="true">
      <g fill="currentColor">
        <ellipse cx="32" cy="43" rx="14" ry="12" />
        <ellipse cx="13" cy="27" rx="6" ry="7.5" />
        <ellipse cx="24.5" cy="15" rx="6" ry="7.5" />
        <ellipse cx="39.5" cy="15" rx="6" ry="7.5" />
        <ellipse cx="51" cy="27" rx="6" ry="7.5" />
      </g>
    </svg>
  )
}

export function IconoCampana(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9" />
      <path d="M10.3 21a1.94 1.94 0 0 0 3.4 0" />
    </Icono>
  )
}

export function IconoUbicacion(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z" />
      <circle cx="12" cy="10" r="3" />
    </Icono>
  )
}

export function IconoCheck(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="M20 6 9 17l-5-5" />
    </Icono>
  )
}

export function IconoCruz(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="M18 6 6 18M6 6l12 12" />
    </Icono>
  )
}

export function IconoFlecha(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="m9 18 6-6-6-6" />
    </Icono>
  )
}

export function IconoVolver(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="m15 18-6-6 6-6" />
    </Icono>
  )
}

export function IconoTacho(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="M3 6h18M8 6V4h8v2M19 6l-1 14H6L5 6" />
    </Icono>
  )
}

export function IconoMas(props: PropsIcono) {
  return (
    <Icono {...props}>
      <path d="M12 5v14M5 12h14" />
    </Icono>
  )
}
