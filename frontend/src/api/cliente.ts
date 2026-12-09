// Cliente HTTP de la API: arma la URL, agrega el token y traduce los errores.
// Todas las llamadas al backend pasan por pedir(), así el manejo de errores es uno solo.

// URL base de la API.
// - En desarrollo queda vacía: Vite redirige /api al backend (ver vite.config.ts).
// - En producción se define VITE_API_URL con la URL pública del backend.
export const API_URL = import.meta.env.VITE_API_URL ?? ''

/**
 * Error que devuelve la API. El backend responde los errores en formato ProblemDetail:
 * { title, status, detail } y, si fallaron validaciones, una lista "errores" con { campo, mensaje }.
 */
export class ErrorApi extends Error {
  readonly estado: number
  /** Errores por campo (campo → mensaje), para mostrarlos al lado de cada input */
  readonly errores: Record<string, string>

  constructor(estado: number, mensaje: string, errores: Record<string, string> = {}) {
    super(mensaje)
    this.name = 'ErrorApi'
    this.estado = estado
    this.errores = errores
  }
}

// ---- Token de la sesión -------------------------------------------------
// Lo maneja SesionProvider: el cliente solo lo lee para mandarlo en cada pedido.
let tokenActual: string | null = null

export function usarToken(token: string | null) {
  tokenActual = token
}

// Si la API responde 401 a un pedido que llevaba token, la sesión venció.
let alVencerSesion: () => void = () => {}

export function alVencerLaSesion(accion: () => void) {
  alVencerSesion = accion
}

// ---- Aviso de "servidor despertando" ------------------------------------
// El plan gratis de Render duerme el backend tras 15 minutos sin uso y el primer pedido
// tarda alrededor de un minuto. Si un pedido pasa de 3 segundos, avisamos en pantalla.
const ESPERA_PARA_AVISAR_MS = 3000
const oyentesDeLentitud = new Set<(pedidosLentos: number) => void>()
let pedidosLentos = 0

export function escucharLentitud(oyente: (pedidosLentos: number) => void): () => void {
  oyentesDeLentitud.add(oyente)
  return () => {
    oyentesDeLentitud.delete(oyente)
  }
}

function sumarPedidoLento(cambio: number) {
  pedidosLentos += cambio
  oyentesDeLentitud.forEach((oyente) => oyente(pedidosLentos))
}

// ---- El pedido en sí ----------------------------------------------------
type Metodo = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export async function pedir<T>(metodo: Metodo, ruta: string, cuerpo?: unknown): Promise<T> {
  // Accept-Language: los mensajes de validación del backend salen en castellano aunque el navegador esté en otro idioma
  const encabezados: Record<string, string> = { Accept: 'application/json', 'Accept-Language': 'es-AR' }
  if (cuerpo !== undefined) encabezados['Content-Type'] = 'application/json'
  if (tokenActual) encabezados.Authorization = `Bearer ${tokenActual}`

  let avisoMostrado = false
  const temporizador = setTimeout(() => {
    avisoMostrado = true
    sumarPedidoLento(+1)
  }, ESPERA_PARA_AVISAR_MS)

  let respuesta: Response
  try {
    respuesta = await fetch(API_URL + ruta, {
      method: metodo,
      headers: encabezados,
      body: cuerpo === undefined ? undefined : JSON.stringify(cuerpo),
    })
  } catch {
    throw new ErrorApi(0, 'No se pudo conectar con el servidor. Revisá tu conexión y probá de nuevo.')
  } finally {
    clearTimeout(temporizador)
    if (avisoMostrado) sumarPedidoLento(-1)
  }

  const datos = await leerJson(respuesta)
  if (!respuesta.ok) {
    if (respuesta.status === 401 && tokenActual) alVencerSesion()
    throw aErrorApi(respuesta.status, datos)
  }
  return datos as T
}

async function leerJson(respuesta: Response): Promise<unknown> {
  const texto = await respuesta.text()
  if (!texto) return undefined
  try {
    return JSON.parse(texto)
  } catch {
    return undefined
  }
}

interface ProblemDetail {
  title?: string
  detail?: string
  errores?: { campo: string; mensaje: string }[]
}

const MENSAJES_POR_ESTADO: Record<number, string> = {
  400: 'Hay datos para revisar.',
  401: 'Tenés que iniciar sesión.',
  403: 'No tenés permiso para hacer esto.',
  404: 'No encontramos lo que buscabas.',
  409: 'No se pudo completar la operación.',
}

function aErrorApi(estado: number, datos: unknown): ErrorApi {
  const problema = (datos ?? {}) as ProblemDetail
  const mensaje =
    problema.detail ?? problema.title ?? MENSAJES_POR_ESTADO[estado] ?? `Error del servidor (${estado}).`
  const errores = Object.fromEntries((problema.errores ?? []).map((e) => [e.campo, e.mensaje]))
  return new ErrorApi(estado, mensaje, errores)
}

/** Convierte cualquier error en ErrorApi, para mostrarlo siempre igual. */
export function comoErrorApi(error: unknown): ErrorApi {
  if (error instanceof ErrorApi) return error
  return new ErrorApi(0, error instanceof Error ? error.message : 'Ocurrió un error inesperado.')
}
