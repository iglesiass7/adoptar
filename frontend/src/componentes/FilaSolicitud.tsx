import { Link } from 'react-router'
import type { SolicitudResumen } from '../api/tipos'
import { fechaDeInstante } from '../util/formato'
import { IconoFlecha } from './Iconos'
import { InsigniaSolicitud } from './Insignias'

/** Una solicitud en los listados. El adoptante ve la mascota; el refugio, quién la pidió y para qué mascota. */
export function FilaSolicitud({ solicitud, paraRefugio = false }: { solicitud: SolicitudResumen; paraRefugio?: boolean }) {
  return (
    <li>
      <Link to={`/solicitudes/${solicitud.id}`} className="fila">
        <div className="fila-principal">
          <span className="fila-titulo">{paraRefugio ? solicitud.nombreAdoptante : solicitud.nombreMascota}</span>
          <span className="detalle-suave">
            {paraRefugio && `Para ${solicitud.nombreMascota} · `}
            Enviada el {fechaDeInstante(solicitud.createdAt)} · #{solicitud.id}
          </span>
        </div>
        <InsigniaSolicitud estado={solicitud.estado} />
        <span className="fila-flecha">
          <IconoFlecha />
        </span>
      </Link>
    </li>
  )
}
