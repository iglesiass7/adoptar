// CU · Ver las solicitudes recibidas por el refugio, con filtro por estado y por mascota.
import { useSearchParams } from 'react-router'
import { mascotas, solicitudes } from '../../api/servicios'
import { ESTADOS_SOLICITUD, type EstadoSolicitud } from '../../api/tipos'
import { Cargando, MensajeError, TituloPagina, Vacio } from '../../componentes/Estados'
import { FilaSolicitud } from '../../componentes/FilaSolicitud'
import { Campo } from '../../componentes/Formulario'
import { Paginacion } from '../../componentes/Paginacion'
import { useSesion } from '../../sesion/sesion'
import { conParametro, numeroDePagina, opcion } from '../../util/parametros'
import { useCarga } from '../../util/useCarga'

export default function SolicitudesRecibidas() {
  const { usuario } = useSesion()
  const [parametros, setParametros] = useSearchParams()
  const estado = opcion<EstadoSolicitud>(parametros.get('estado'), ESTADOS_SOLICITUD)
  const mascotaId = Number(parametros.get('mascota')) || undefined
  const pagina = numeroDePagina(parametros)

  const carga = useCarga(() => solicitudes.recibidas({ estado, mascotaId, pagina }), [estado, mascotaId, pagina])
  // Para el filtro por mascota: todas las del refugio, en cualquier estado
  const propias = useCarga(
    () => mascotas.buscar({ refugioId: usuario?.id, soloDisponibles: false, porPagina: 100 }),
    [usuario?.id],
  )

  const cambiar = (clave: string, valor: string) =>
    setParametros((actuales) => conParametro(actuales, clave, valor), { replace: clave !== 'pagina' })
  const hayFiltros = Boolean(estado || mascotaId)

  return (
    <>
      <TituloPagina titulo="Solicitudes recibidas" bajada="Entrá a cada una para revisarla y avanzarla." />

      <div className="filtros-linea">
        <Campo etiqueta="Estado">
          <select value={estado ?? ''} onChange={(e) => cambiar('estado', e.target.value)}>
            <option value="">Todos</option>
            {Object.entries(ESTADOS_SOLICITUD).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </Campo>
        <Campo etiqueta="Mascota">
          <select value={mascotaId ?? ''} onChange={(e) => cambiar('mascota', e.target.value)}>
            <option value="">Todas</option>
            {propias.datos?.contenido.map((mascota) => (
              <option key={mascota.id} value={mascota.id}>
                {mascota.nombre}
              </option>
            ))}
          </select>
        </Campo>
        {hayFiltros && (
          <button type="button" className="boton boton-texto" onClick={() => setParametros({}, { replace: true })}>
            Limpiar filtros
          </button>
        )}
      </div>

      {carga.error ? (
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      ) : !carga.datos ? (
        <Cargando />
      ) : carga.datos.contenido.length === 0 ? (
        <Vacio titulo={hayFiltros ? 'No hay solicitudes con esos filtros' : 'Todavía no recibiste solicitudes'}>
          {!hayFiltros && (
            <p className="detalle-suave">Cuando un adoptante se postule para una de tus mascotas, la vas a ver acá.</p>
          )}
        </Vacio>
      ) : (
        <>
          <ul className="lista">
            {carga.datos.contenido.map((solicitud) => (
              <FilaSolicitud key={solicitud.id} solicitud={solicitud} paraRefugio />
            ))}
          </ul>
          <Paginacion
            pagina={carga.datos.pagina}
            totalPaginas={carga.datos.totalPaginas}
            alCambiar={(nueva) => cambiar('pagina', nueva > 0 ? String(nueva) : '')}
          />
        </>
      )}
    </>
  )
}
