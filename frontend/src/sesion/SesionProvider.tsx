import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { alVencerLaSesion, usarToken } from '../api/cliente'
import { auth } from '../api/servicios'
import type { Usuario } from '../api/tipos'
import { ContextoSesion, type Sesion, type ValorSesion } from './sesion'

// La sesión se guarda en el navegador para no tener que iniciar sesión en cada recarga.
const CLAVE = 'adoptar.sesion'

function leerSesionGuardada(): Sesion | null {
  try {
    const texto = localStorage.getItem(CLAVE)
    if (!texto) return null
    const sesion = JSON.parse(texto) as Sesion
    // Un token vencido no sirve: mejor empezar sin sesión
    if (new Date(sesion.expiraEn).getTime() <= Date.now()) return null
    return sesion
  } catch {
    return null
  }
}

function guardarSesion(sesion: Sesion | null) {
  try {
    if (sesion) localStorage.setItem(CLAVE, JSON.stringify(sesion))
    else localStorage.removeItem(CLAVE)
  } catch {
    // Si el navegador no deja guardar (modo privado, por ejemplo), la sesión dura hasta recargar
  }
}

/**
 * Cierra la sesión y recarga la app desde cero en `destino`.
 * Recargar asegura que no quede en memoria nada del usuario anterior, y evita que la pantalla
 * protegida que estaba abierta mande a "Ingresar" en el medio.
 */
function cerrarSesionYRecargar(destino: string) {
  guardarSesion(null)
  usarToken(null)
  window.location.assign(destino)
}

// Se lee una sola vez, al cargar la página. El cliente HTTP necesita el token desde el primer
// pedido, así que se lo pasamos acá y no en un efecto (los efectos corren después que los de los hijos).
const sesionInicial = leerSesionGuardada()
usarToken(sesionInicial?.token ?? null)

export function SesionProvider({ children }: { children: ReactNode }) {
  const [sesion, setSesion] = useState<Sesion | null>(sesionInicial)

  const cambiarSesion = useCallback((nueva: Sesion) => {
    usarToken(nueva.token)
    guardarSesion(nueva)
    setSesion(nueva)
  }, [])

  const ingresar = useCallback(
    async (email: string, password: string) => {
      const respuesta = await auth.ingresar(email, password)
      cambiarSesion({ token: respuesta.token, expiraEn: respuesta.expiraEn, usuario: respuesta.usuario })
      return respuesta.usuario
    },
    [cambiarSesion],
  )

  const salir = useCallback(() => cerrarSesionYRecargar('/'), [])

  const actualizarUsuario = useCallback(
    (usuario: Usuario) => {
      if (sesion) cambiarSesion({ ...sesion, usuario })
    },
    [sesion, cambiarSesion],
  )

  // Si la API dice que el token ya no sirve (venció o desactivaron la cuenta), se cierra la sesión
  // y se pide ingresar de nuevo; después de ingresar se vuelve a la pantalla donde estaba.
  useEffect(() => {
    alVencerLaSesion(() => {
      const desde = encodeURIComponent(window.location.pathname + window.location.search)
      cerrarSesionYRecargar(`/ingresar?vencida=1&desde=${desde}`)
    })
  }, [])

  const valor = useMemo<ValorSesion>(
    () => ({
      usuario: sesion?.usuario ?? null,
      rol: sesion?.usuario.rol ?? null,
      ingresar,
      salir,
      actualizarUsuario,
    }),
    [sesion, ingresar, salir, actualizarUsuario],
  )

  return <ContextoSesion.Provider value={valor}>{children}</ContextoSesion.Provider>
}
