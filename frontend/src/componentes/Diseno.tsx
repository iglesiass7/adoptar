// Estructura común de todas las pantallas: encabezado con navegación según el rol,
// aviso de "servidor despertando", contenido y pie.
import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router'
import { escucharLentitud } from '../api/cliente'
import { notificaciones } from '../api/servicios'
import type { Rol } from '../api/tipos'
import { inicioSegunRol, useSesion } from '../sesion/sesion'
import { EVENTO_NOTIFICACIONES } from '../util/eventos'
import { Huella, IconoCampana } from './Iconos'

interface Enlace {
  a: string
  texto: string
  /** Solo marcar como activo si la ruta es exactamente esta (para "/" y "/panel") */
  exacto?: boolean
}

const ENLACES: Record<Rol | 'VISITANTE', Enlace[]> = {
  VISITANTE: [{ a: '/', texto: 'Adoptar', exacto: true }],
  ADOPTANTE: [
    { a: '/', texto: 'Adoptar', exacto: true },
    { a: '/mis-solicitudes', texto: 'Mis solicitudes' },
    { a: '/perfil', texto: 'Mi perfil' },
  ],
  REFUGIO: [
    { a: '/panel', texto: 'Panel', exacto: true },
    { a: '/panel/solicitudes', texto: 'Solicitudes' },
    { a: '/panel/cuestionario', texto: 'Cuestionario' },
    { a: '/', texto: 'Catálogo', exacto: true },
  ],
  ADMIN: [
    { a: '/admin/refugios', texto: 'Refugios' },
    { a: '/admin/usuarios', texto: 'Usuarios' },
    { a: '/', texto: 'Catálogo', exacto: true },
  ],
}

export function Diseno() {
  const { usuario, salir } = useSesion()
  const { pathname } = useLocation()
  const noLeidas = useNoLeidas(usuario?.id, pathname)
  const servidorLento = useServidorLento()

  // Al cambiar de pantalla, volver arriba (como al navegar entre páginas comunes)
  useEffect(() => {
    window.scrollTo(0, 0)
  }, [pathname])

  const enlaces = ENLACES[usuario?.rol ?? 'VISITANTE']
  const primerNombre = usuario?.nombre.split(' ')[0]

  return (
    <>
      <a className="saltar" href="#contenido">
        Saltar al contenido
      </a>
      <header className="cabecera">
        <div className="cabecera-contenido">
          <Link to={usuario ? inicioSegunRol(usuario.rol) : '/'} className="marca">
            <Huella tamanio={30} />
            <span>AdoptAR</span>
          </Link>

          <nav className={`nav ${enlaces.length === 1 ? 'nav-unica' : ''}`} aria-label="Principal">
            {enlaces.map((enlace) => (
              <NavLink key={enlace.a + enlace.texto} to={enlace.a} end={enlace.exacto}>
                {enlace.texto}
              </NavLink>
            ))}
          </nav>

          <div className="cuenta">
            {usuario ? (
              <>
                <Link
                  to="/notificaciones"
                  className="campana"
                  aria-label={noLeidas > 0 ? `Notificaciones: ${noLeidas} sin leer` : 'Notificaciones'}
                >
                  <IconoCampana tamanio={22} />
                  {noLeidas > 0 && <span className="contador">{noLeidas > 9 ? '9+' : noLeidas}</span>}
                </Link>
                <Link to="/cuenta" className="nombre-usuario" title="Mi cuenta">
                  {primerNombre}
                </Link>
                <button type="button" className="boton boton-texto boton-chico" onClick={salir}>
                  Salir
                </button>
              </>
            ) : (
              <>
                <Link to="/ingresar" className="boton boton-texto boton-chico">
                  Ingresar
                </Link>
                <Link to="/registro" className="boton boton-chico">
                  Crear cuenta
                </Link>
              </>
            )}
          </div>
        </div>
      </header>

      {servidorLento && (
        <div className="banner-lento" role="status">
          <span className="ruedita" aria-hidden="true" />
          El servidor se está despertando: en el plan gratuito se apaga si nadie lo usa y tarda hasta un minuto en
          volver. Ya casi…
        </div>
      )}

      <main id="contenido" className="contenedor">
        <Outlet />
      </main>

      <footer className="pie">
        <p>
          <Huella tamanio={16} /> AdoptAR · Trabajo práctico de Diseño de Sistemas · UTN FRBA
        </p>
        <p>
          <Link to="/estado">Estado del sistema</Link>
        </p>
      </footer>
    </>
  )
}

/** Cantidad de notificaciones sin leer: se consulta al entrar, al cambiar de pantalla y cada minuto */
function useNoLeidas(usuarioId: number | undefined, pathname: string): number {
  const [estado, setEstado] = useState<{ usuarioId?: number; cantidad: number }>({ cantidad: 0 })

  useEffect(() => {
    if (!usuarioId) return
    let vigente = true
    const consultar = () => {
      notificaciones.cantidadNoLeidas().then(
        (cantidad) => {
          if (vigente) setEstado({ usuarioId, cantidad })
        },
        () => {
          // Si falla (servidor dormido, sin conexión) se deja el número anterior
        },
      )
    }
    consultar()
    const intervalo = window.setInterval(consultar, 60_000)
    window.addEventListener(EVENTO_NOTIFICACIONES, consultar)
    return () => {
      vigente = false
      window.clearInterval(intervalo)
      window.removeEventListener(EVENTO_NOTIFICACIONES, consultar)
    }
  }, [usuarioId, pathname])

  // Si se cerró la sesión o entró otro usuario, no mostrar el número del anterior
  return estado.usuarioId === usuarioId ? estado.cantidad : 0
}

/** true mientras haya algún pedido a la API que tarda más de 3 segundos */
function useServidorLento(): boolean {
  const [pedidosLentos, setPedidosLentos] = useState(0)
  useEffect(() => escucharLentitud(setPedidosLentos), [])
  return pedidosLentos > 0
}
