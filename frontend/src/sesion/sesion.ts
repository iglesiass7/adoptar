// Sesión del usuario: quién inició sesión y con qué token.
// SesionProvider la guarda y cualquier componente la lee con useSesion().
import { createContext, useContext } from 'react'
import type { Rol, Usuario } from '../api/tipos'

export interface Sesion {
  token: string
  expiraEn: string
  usuario: Usuario
}

export interface ValorSesion {
  usuario: Usuario | null
  rol: Rol | null
  ingresar: (email: string, password: string) => Promise<Usuario>
  salir: () => void
  /** Después de editar los datos de la cuenta, para que el nombre se actualice en el encabezado */
  actualizarUsuario: (usuario: Usuario) => void
}

export const ContextoSesion = createContext<ValorSesion | null>(null)

export function useSesion(): ValorSesion {
  const valor = useContext(ContextoSesion)
  if (!valor) throw new Error('useSesion se tiene que usar dentro de <SesionProvider>')
  return valor
}

/** A dónde va cada rol después de iniciar sesión */
export function inicioSegunRol(rol: Rol): string {
  if (rol === 'REFUGIO') return '/panel'
  if (rol === 'ADMIN') return '/admin/refugios'
  return '/'
}
