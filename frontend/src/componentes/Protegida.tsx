import type { ReactNode } from 'react'
import { Link, Navigate, useLocation } from 'react-router'
import { ROLES, type Rol } from '../api/tipos'
import { inicioSegunRol, useSesion } from '../sesion/sesion'
import { Vacio } from './Estados'

/**
 * Pantalla que necesita sesión iniciada (y, si se indica, uno de ciertos roles).
 * Sin sesión manda a "Ingresar" y, al entrar, vuelve a donde estaba.
 * Es solo para la navegación: la seguridad de verdad la controla el backend en cada pedido.
 */
export function Protegida({ roles, children }: { roles?: Rol[]; children: ReactNode }) {
  const { usuario } = useSesion()
  const ubicacion = useLocation()

  if (!usuario) {
    const desde = encodeURIComponent(ubicacion.pathname + ubicacion.search)
    return <Navigate to={`/ingresar?desde=${desde}`} replace />
  }
  if (roles && !roles.includes(usuario.rol)) {
    return (
      <Vacio titulo="Esta sección no está disponible para tu cuenta">
        <p className="detalle-suave">
          Es para {roles.map((rol) => ROLES[rol].toLowerCase()).join(' o ')}. Entraste como{' '}
          {ROLES[usuario.rol].toLowerCase()}.
        </p>
        <Link to={inicioSegunRol(usuario.rol)} className="boton">
          Ir al inicio
        </Link>
      </Vacio>
    )
  }
  return children
}
