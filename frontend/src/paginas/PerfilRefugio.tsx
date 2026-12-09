// Perfil público de un refugio con sus mascotas disponibles.
import { useParams } from 'react-router'
import { mascotas, refugios } from '../api/servicios'
import { Cargando, MensajeError, Vacio, Volver } from '../componentes/Estados'
import { IconoUbicacion } from '../componentes/Iconos'
import { InsigniaVerificacion } from '../componentes/Insignias'
import { TarjetaMascota } from '../componentes/TarjetaMascota'
import { plural } from '../util/formato'
import { useCarga } from '../util/useCarga'

export default function PerfilRefugio() {
  const { id = '' } = useParams()
  const refugio = useCarga(() => refugios.perfilPublico(id), [id])
  const disponibles = useCarga(() => mascotas.buscar({ refugioId: Number(id), porPagina: 48 }), [id])

  if (refugio.error) {
    return (
      <>
        <Volver a="/" texto="Volver al catálogo" />
        <MensajeError error={refugio.error} reintentar={refugio.recargar} />
      </>
    )
  }
  if (!refugio.datos) return <Cargando />

  const r = refugio.datos
  return (
    <>
      <Volver a="/" texto="Volver al catálogo" />
      <header className="perfil-refugio">
        <div className="avatar-refugio" aria-hidden="true">
          {r.razonSocial.charAt(0)}
        </div>
        <div className="perfil-refugio-datos">
          <div className="ficha-titulo">
            <h1>{r.razonSocial}</h1>
            <InsigniaVerificacion estado={r.estadoVerificacion} />
          </div>
          <p className="detalle-suave lugar">
            <IconoUbicacion tamanio={15} />
            {r.direccion ? `${r.direccion}, ` : ''}
            {r.localidad}, {r.provincia}
          </p>
          {r.descripcion && <p className="texto-largo">{r.descripcion}</p>}
          <p className="detalle-suave">CUIT {r.cuit}</p>
        </div>
      </header>

      <div className="seccion-titulo">
        <h2>Mascotas en adopción</h2>
        {disponibles.datos && (
          <span className="detalle-suave">{plural(disponibles.datos.totalElementos, 'disponible', 'disponibles')}</span>
        )}
      </div>
      {disponibles.error ? (
        <MensajeError error={disponibles.error} reintentar={disponibles.recargar} />
      ) : !disponibles.datos ? (
        <Cargando />
      ) : disponibles.datos.contenido.length === 0 ? (
        <Vacio titulo="Este refugio no tiene mascotas disponibles ahora" />
      ) : (
        <div className="grilla-mascotas">
          {disponibles.datos.contenido.map((mascota) => (
            <TarjetaMascota key={mascota.id} mascota={mascota} />
          ))}
        </div>
      )}
    </>
  )
}
