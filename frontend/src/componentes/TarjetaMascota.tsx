import type { ReactNode } from 'react'
import { Link } from 'react-router'
import { ESPECIES, SEXOS, TAMANIOS, type MascotaResumen } from '../api/tipos'
import { edad } from '../util/formato'
import { FotoMascota } from './FotoMascota'
import { IconoUbicacion } from './Iconos'
import { InsigniaMascota } from './Insignias'

/** Tarjeta de una mascota en las grillas (catálogo, perfil del refugio, panel) */
export function TarjetaMascota({
  mascota,
  acciones,
  mostrarEstado = false,
}: {
  mascota: MascotaResumen
  /** Botones extra abajo de la tarjeta (en el panel del refugio: editar, dar de baja) */
  acciones?: ReactNode
  /** Mostrar la etiqueta de estado aunque esté disponible */
  mostrarEstado?: boolean
}) {
  return (
    <article className="tarjeta-mascota">
      <Link to={`/mascotas/${mascota.id}`} className="tarjeta-mascota-enlace">
        <FotoMascota url={mascota.fotoPrincipal} nombre={mascota.nombre} especie={mascota.especie} />
        <div className="tarjeta-mascota-cuerpo">
          <div className="tarjeta-mascota-titulo">
            <h3>{mascota.nombre}</h3>
            {(mostrarEstado || mascota.estado !== 'DISPONIBLE') && <InsigniaMascota estado={mascota.estado} />}
          </div>
          <p className="rasgos">
            {ESPECIES[mascota.especie]} · {SEXOS[mascota.sexo]} · {TAMANIOS[mascota.tamanio]}
          </p>
          <p className="detalle-suave">{edad(mascota.edadAproxAnios)}</p>
          <p className="detalle-suave lugar">
            <IconoUbicacion tamanio={15} />
            {mascota.localidad}, {mascota.provincia}
          </p>
        </div>
      </Link>
      {acciones && <div className="tarjeta-mascota-acciones">{acciones}</div>}
    </article>
  )
}
