// Lectura segura de los parámetros de la URL (filtros y página de los listados).

/** Toma un valor de la URL solo si es una de las opciones válidas: si alguien escribe cualquier cosa, se ignora */
export function opcion<T extends string>(valor: string | null, opciones: Record<T, string>): T | undefined {
  return valor !== null && Object.hasOwn(opciones, valor) ? (valor as T) : undefined
}

/** Número de página (empieza en 0); cualquier valor raro cuenta como la primera */
export function numeroDePagina(parametros: URLSearchParams): number {
  return Math.max(0, Math.floor(Number(parametros.get('pagina'))) || 0)
}

/**
 * Valida una ruta recibida por la URL (por ejemplo ?desde=/panel) antes de navegar a ella:
 * tiene que ser de esta app ("/algo"), nunca otro sitio ("//sitio.com", "https://…").
 */
export function rutaInterna(valor: string | null): string | null {
  if (!valor || !valor.startsWith('/') || valor.startsWith('//') || valor.includes('\\')) return null
  return valor
}

/** Copia los parámetros cambiando uno (vacío = se borra). Al cambiar un filtro se vuelve a la página 1. */
export function conParametro(actuales: URLSearchParams, clave: string, valor: string): URLSearchParams {
  const nuevos = new URLSearchParams(actuales)
  if (valor) nuevos.set(clave, valor)
  else nuevos.delete(clave)
  if (clave !== 'pagina') nuevos.delete('pagina')
  return nuevos
}
