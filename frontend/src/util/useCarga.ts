// Hooks para hablar con la API desde las pantallas:
// - useCarga: trae datos al mostrar la pantalla (y cuando cambian sus parámetros).
// - useEnvio: manda un formulario o una acción y guarda el error para mostrarlo.
import { useCallback, useEffect, useEffectEvent, useState, type DependencyList } from 'react'
import { comoErrorApi, ErrorApi } from '../api/cliente'

interface Resultado<T> {
  clave: string
  datos?: T
  error?: ErrorApi
}

export interface Carga<T> {
  /** Los datos de la consulta actual (undefined mientras carga o si falló) */
  datos: T | undefined
  /** Los últimos datos que llegaron, aunque sean de una consulta anterior (para no dejar la pantalla en blanco) */
  anteriores: T | undefined
  error: ErrorApi | null
  cargando: boolean
  /** Vuelve a pedir los datos */
  recargar: () => void
  /** Cambia los datos en pantalla sin volver a pedirlos (por ejemplo, con lo que devolvió una acción) */
  cambiarDatos: (cambio: (actuales: T) => T) => void
}

/**
 * Trae datos con la función `cargar` cada vez que cambia algo de `dependencias`.
 * Si llega la respuesta de una consulta vieja (el usuario cambió de filtro mientras tanto), se descarta.
 */
export function useCarga<T>(cargar: () => Promise<T>, dependencias: DependencyList): Carga<T> {
  const [version, setVersion] = useState(0)
  const [resultado, setResultado] = useState<Resultado<T> | null>(null)
  // Siempre usa la última versión de `cargar` sin tener que ponerla en las dependencias del efecto
  const ejecutar = useEffectEvent(cargar)

  // Cada combinación de parámetros (y cada recarga) es una consulta distinta
  const clave = `${JSON.stringify(dependencias)}#${version}`

  useEffect(() => {
    let vigente = true
    ejecutar().then(
      (datos) => {
        if (vigente) setResultado({ clave, datos })
      },
      (error: unknown) => {
        if (vigente) setResultado({ clave, error: comoErrorApi(error) })
      },
    )
    return () => {
      vigente = false
    }
  }, [clave])

  const recargar = useCallback(() => setVersion((v) => v + 1), [])
  const cambiarDatos = useCallback((cambio: (actuales: T) => T) => {
    setResultado((r) => (r && r.datos !== undefined ? { ...r, datos: cambio(r.datos) } : r))
  }, [])

  const alDia = resultado?.clave === clave
  return {
    datos: alDia ? resultado.datos : undefined,
    anteriores: resultado?.datos,
    error: alDia ? (resultado.error ?? null) : null,
    cargando: !alDia,
    recargar,
    cambiarDatos,
  }
}

/** Para usar en un .catch(): si la API respondió 404 devuelve `valor`, si no, sigue con el error */
export function si404<T>(valor: T) {
  return (error: unknown): T => {
    if (error instanceof ErrorApi && error.estado === 404) return valor
    throw error
  }
}

export interface Envio {
  enviando: boolean
  error: ErrorApi | null
  /** Errores por campo que mandó el backend (campo → mensaje) */
  errores: Record<string, string>
  /** Ejecuta la acción; devuelve true si salió bien. Si falla, el error queda en `error`. */
  enviar: (accion: () => Promise<void>) => Promise<boolean>
  limpiarError: () => void
}

export function useEnvio(): Envio {
  const [enviando, setEnviando] = useState(false)
  const [error, setError] = useState<ErrorApi | null>(null)

  const enviar = useCallback(async (accion: () => Promise<void>) => {
    setEnviando(true)
    setError(null)
    try {
      await accion()
      return true
    } catch (e) {
      setError(comoErrorApi(e))
      return false
    } finally {
      setEnviando(false)
    }
  }, [])

  const limpiarError = useCallback(() => setError(null), [])

  return { enviando, error, errores: error?.errores ?? {}, enviar, limpiarError }
}
