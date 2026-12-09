// CU · Ver notificaciones: avisos de cada cambio de estado de las solicitudes.
import { Link } from 'react-router'
import { notificaciones } from '../api/servicios'
import type { Notificacion } from '../api/tipos'
import { Cargando, MensajeError, TituloPagina, Vacio } from '../componentes/Estados'
import { IconoTacho } from '../componentes/Iconos'
import { useSesion } from '../sesion/sesion'
import { avisarCambioEnNotificaciones } from '../util/eventos'
import { haceCuanto } from '../util/formato'
import { useCarga, useEnvio } from '../util/useCarga'

export default function Notificaciones() {
  const { rol } = useSesion()
  const carga = useCarga(() => notificaciones.listar(), [])
  const { enviando, error, enviar } = useEnvio()

  const lista = carga.datos
  const sinLeer = lista?.filter((n) => !n.leida).length ?? 0

  const cambiar = (accion: () => Promise<void>) =>
    enviar(async () => {
      await accion()
      avisarCambioEnNotificaciones()
    })

  const marcarLeida = (notificacion: Notificacion) =>
    cambiar(async () => {
      const actualizada = await notificaciones.marcarLeida(notificacion.id)
      carga.cambiarDatos((todas) => todas.map((n) => (n.id === actualizada.id ? actualizada : n)))
    })

  const marcarTodas = () =>
    cambiar(async () => {
      await notificaciones.marcarTodas()
      carga.cambiarDatos((todas) => todas.map((n) => ({ ...n, leida: true })))
    })

  const borrar = (notificacion: Notificacion) =>
    cambiar(async () => {
      await notificaciones.borrar(notificacion.id)
      carga.cambiarDatos((todas) => todas.filter((n) => n.id !== notificacion.id))
    })

  return (
    <div className="mediano">
      <TituloPagina titulo="Notificaciones" bajada={sinLeer > 0 ? `${sinLeer} sin leer` : lista ? 'Estás al día' : undefined}>
        {sinLeer > 0 && (
          <button type="button" className="boton boton-secundario boton-chico" disabled={enviando} onClick={marcarTodas}>
            Marcar todas como leídas
          </button>
        )}
      </TituloPagina>

      <MensajeError error={error} />

      {carga.error ? (
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      ) : !lista ? (
        <Cargando />
      ) : lista.length === 0 ? (
        <Vacio titulo="No tenés notificaciones">
          <p className="detalle-suave">Te avisamos acá cada vez que cambie el estado de una solicitud.</p>
        </Vacio>
      ) : (
        <ul className="lista">
          {lista.map((n) => (
            <li key={n.id} className={`fila ${n.leida ? '' : 'notificacion-nueva'}`}>
              <span className={`punto-nueva ${n.leida ? 'punto-leida' : ''}`} aria-hidden="true" />
              <div className="fila-principal">
                <span className={n.leida ? '' : 'fila-titulo'}>
                  {!n.leida && <span className="oculto-visual">Sin leer: </span>}
                  {n.mensaje}
                </span>
                <span className="detalle-suave">{haceCuanto(n.fechaCreacion)}</span>
              </div>
              <div className="etiquetas">
                {!n.leida && (
                  <button
                    type="button"
                    className="boton boton-texto boton-chico"
                    disabled={enviando}
                    onClick={() => marcarLeida(n)}
                  >
                    Marcar como leída
                  </button>
                )}
                <button
                  type="button"
                  className="boton-icono peligro"
                  aria-label="Borrar notificación"
                  title="Borrar"
                  disabled={enviando}
                  onClick={() => borrar(n)}
                >
                  <IconoTacho tamanio={18} />
                </button>
              </div>
            </li>
          ))}
        </ul>
      )}

      {rol !== 'ADMIN' && (
        <p className="al-pie">
          <Link to={rol === 'REFUGIO' ? '/panel/solicitudes' : '/mis-solicitudes'}>
            Ir a {rol === 'REFUGIO' ? 'las solicitudes recibidas' : 'mis solicitudes'}
          </Link>
        </p>
      )}
    </div>
  )
}
