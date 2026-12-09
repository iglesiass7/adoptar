// CU · Ver mis solicitudes (adoptante), con filtro por estado.
import { Link, useSearchParams } from 'react-router'
import { solicitudes } from '../../api/servicios'
import { ESTADOS_SOLICITUD, type EstadoSolicitud } from '../../api/tipos'
import { Cargando, MensajeError, TituloPagina, Vacio } from '../../componentes/Estados'
import { FilaSolicitud } from '../../componentes/FilaSolicitud'
import { Campo } from '../../componentes/Formulario'
import { Paginacion } from '../../componentes/Paginacion'
import { conParametro, numeroDePagina, opcion } from '../../util/parametros'
import { useCarga } from '../../util/useCarga'

export default function MisSolicitudes() {
  const [parametros, setParametros] = useSearchParams()
  const estado = opcion<EstadoSolicitud>(parametros.get('estado'), ESTADOS_SOLICITUD)
  const pagina = numeroDePagina(parametros)
  const carga = useCarga(() => solicitudes.mias({ estado, pagina }), [estado, pagina])

  const cambiar = (clave: string, valor: string) =>
    setParametros((actuales) => conParametro(actuales, clave, valor), { replace: clave !== 'pagina' })

  return (
    <>
      <TituloPagina titulo="Mis solicitudes" bajada="Seguí en qué etapa está cada una.">
        <Link to="/" className="boton boton-secundario">
          Ver mascotas
        </Link>
      </TituloPagina>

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
      </div>

      {carga.error ? (
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      ) : !carga.datos ? (
        <Cargando />
      ) : carga.datos.contenido.length === 0 ? (
        <Vacio titulo={estado ? `No tenés solicitudes en estado "${ESTADOS_SOLICITUD[estado]}"` : 'Todavía no enviaste solicitudes'}>
          {!estado && (
            <Link to="/" className="boton">
              Buscar una mascota
            </Link>
          )}
        </Vacio>
      ) : (
        <>
          <ul className="lista">
            {carga.datos.contenido.map((solicitud) => (
              <FilaSolicitud key={solicitud.id} solicitud={solicitud} />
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
