// Formatos para mostrar fechas, edades y textos en pantalla (castellano de Argentina).
import type { Sexo } from '../api/tipos'

const MESES = [
  'enero',
  'febrero',
  'marzo',
  'abril',
  'mayo',
  'junio',
  'julio',
  'agosto',
  'septiembre',
  'octubre',
  'noviembre',
  'diciembre',
]

/**
 * Fecha sin hora del backend ("2026-03-05") → "5 de marzo de 2026".
 * Se arma a mano: new Date("2026-03-05") la toma como UTC y en Argentina mostraría el día anterior.
 */
export function fechaLarga(fecha: string | null | undefined): string {
  if (!fecha) return '—'
  const [anio, mes, dia] = fecha.slice(0, 10).split('-').map(Number)
  return `${dia} de ${MESES[mes - 1]} de ${anio}`
}

/** Instante del backend ("2026-12-08T16:45:00Z") → "8 dic 2026, 13:45" en la hora local (formato 24 h) */
export function fechaHora(instante: string | null | undefined): string {
  if (!instante) return '—'
  return new Date(instante).toLocaleString('es-AR', {
    day: 'numeric',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
  })
}

/** Instante del backend → "8 dic 2026" */
export function fechaDeInstante(instante: string | null | undefined): string {
  if (!instante) return '—'
  return new Date(instante).toLocaleDateString('es-AR', { day: 'numeric', month: 'short', year: 'numeric' })
}

const relativo = new Intl.RelativeTimeFormat('es-AR', { numeric: 'auto' })

/** Instante → "hace 5 minutos", "ayer", etc. Pasado un mes muestra la fecha. */
export function haceCuanto(instante: string): string {
  const segundos = Math.round((Date.now() - new Date(instante).getTime()) / 1000)
  if (segundos < 60) return 'recién'
  const minutos = Math.round(segundos / 60)
  if (minutos < 60) return relativo.format(-minutos, 'minute')
  const horas = Math.round(minutos / 60)
  if (horas < 24) return relativo.format(-horas, 'hour')
  const dias = Math.round(horas / 24)
  if (dias < 30) return relativo.format(-dias, 'day')
  return fechaDeInstante(instante)
}

/** Edad aproximada en años (puede no saberse) → texto */
export function edad(anios: number | null | undefined): string {
  if (anios === null || anios === undefined) return 'Edad desconocida'
  if (anios < 1) return 'Menos de 1 año'
  return anios === 1 ? '1 año' : `${anios} años`
}

const dosCifras = (n: number) => String(n).padStart(2, '0')

/** Hoy como "AAAA-MM-DD" en la hora local, para los <input type="date"> */
export function hoyISO(): string {
  const hoy = new Date()
  return `${hoy.getFullYear()}-${dosCifras(hoy.getMonth() + 1)}-${dosCifras(hoy.getDate())}`
}

/** Ahora como "AAAA-MM-DDTHH:mm" en la hora local, para los <input type="datetime-local"> */
export function ahoraLocalISO(): string {
  const ahora = new Date()
  return `${hoyISO()}T${dosCifras(ahora.getHours())}:${dosCifras(ahora.getMinutes())}`
}

/** Elige la palabra según el sexo de la mascota: segunSexo('HEMBRA', 'castrado', 'castrada') → "castrada" */
export function segunSexo(sexo: Sexo, macho: string, hembra: string): string {
  return sexo === 'HEMBRA' ? hembra : macho
}

/** "1 mascota" / "3 mascotas" */
export function plural(cantidad: number, singular: string, pluralTexto = `${singular}s`): string {
  return `${cantidad} ${cantidad === 1 ? singular : pluralTexto}`
}
