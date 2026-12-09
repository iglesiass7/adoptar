// CU · Buscar mascotas: catálogo público con filtros. Los filtros viven en la URL,
// así se pueden compartir ("/?especie=GATO&provincia=Córdoba") y el botón Atrás funciona.
import { useSearchParams } from 'react-router'
import { mascotas } from '../api/servicios'
import {
  ESPECIES,
  PROVINCIAS,
  SEXOS,
  TAMANIOS,
  type Especie,
  type FiltroMascotas,
  type Sexo,
  type Tamanio,
} from '../api/tipos'
import { Cargando, MensajeError, Vacio } from '../componentes/Estados'
import { Campo } from '../componentes/Formulario'
import { Huella } from '../componentes/Iconos'
import { Paginacion } from '../componentes/Paginacion'
import { TarjetaMascota } from '../componentes/TarjetaMascota'
import { plural } from '../util/formato'
import { conParametro, numeroDePagina, opcion } from '../util/parametros'
import { useCarga } from '../util/useCarga'

const POR_PAGINA = 12
const EDADES = [
  { valor: '1', texto: 'Hasta 1 año' },
  { valor: '3', texto: 'Hasta 3 años' },
  { valor: '7', texto: 'Hasta 7 años' },
]
const FILTROS = ['especie', 'tamanio', 'sexo', 'provincia', 'edad']

export default function Catalogo() {
  const [parametros, setParametros] = useSearchParams()
  const provincia = parametros.get('provincia') ?? ''
  const edadMax = parametros.get('edad') ?? ''

  const filtro: FiltroMascotas = {
    especie: opcion<Especie>(parametros.get('especie'), ESPECIES),
    tamanio: opcion<Tamanio>(parametros.get('tamanio'), TAMANIOS),
    sexo: opcion<Sexo>(parametros.get('sexo'), SEXOS),
    provincia: PROVINCIAS.includes(provincia) ? provincia : undefined,
    edadMaxAnios: EDADES.some((e) => e.valor === edadMax) ? Number(edadMax) : undefined,
    pagina: numeroDePagina(parametros),
    porPagina: POR_PAGINA,
  }
  const carga = useCarga(() => mascotas.buscar(filtro), [JSON.stringify(filtro)])
  const hayFiltros = FILTROS.some((clave) => parametros.has(clave))

  function cambiar(clave: string, valor: string) {
    // Los cambios de filtro reemplazan la entrada del historial; los de página suman una (para volver con Atrás)
    setParametros((actuales) => conParametro(actuales, clave, valor), { replace: clave !== 'pagina' })
  }

  function limpiar() {
    setParametros(new URLSearchParams(), { replace: true })
  }

  // Mientras llegan los resultados nuevos se siguen mostrando los anteriores, más claros
  const resultados = carga.datos ?? carga.anteriores

  return (
    <>
      <section className="portada">
        <h1>Encontrá a tu próximo compañero</h1>
        <p>
          Perros, gatos y otras mascotas de refugios verificados esperan una familia. Elegí, mandá tu solicitud y seguí
          cada paso desde acá.
        </p>
        <Huella tamanio={220} />
      </section>

      <form className="filtros" aria-label="Filtros de búsqueda" onSubmit={(e) => e.preventDefault()}>
        <Campo etiqueta="Especie">
          <select value={filtro.especie ?? ''} onChange={(e) => cambiar('especie', e.target.value)}>
            <option value="">Todas</option>
            {Object.entries(ESPECIES).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </Campo>
        <Campo etiqueta="Tamaño">
          <select value={filtro.tamanio ?? ''} onChange={(e) => cambiar('tamanio', e.target.value)}>
            <option value="">Todos</option>
            {Object.entries(TAMANIOS).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </Campo>
        <Campo etiqueta="Sexo">
          <select value={filtro.sexo ?? ''} onChange={(e) => cambiar('sexo', e.target.value)}>
            <option value="">Todos</option>
            {Object.entries(SEXOS).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </Campo>
        <Campo etiqueta="Provincia">
          <select value={filtro.provincia ?? ''} onChange={(e) => cambiar('provincia', e.target.value)}>
            <option value="">Todas</option>
            {PROVINCIAS.map((nombre) => (
              <option key={nombre} value={nombre}>
                {nombre}
              </option>
            ))}
          </select>
        </Campo>
        <Campo etiqueta="Edad">
          <select value={filtro.edadMaxAnios ? edadMax : ''} onChange={(e) => cambiar('edad', e.target.value)}>
            <option value="">Cualquiera</option>
            {EDADES.map((e) => (
              <option key={e.valor} value={e.valor}>
                {e.texto}
              </option>
            ))}
          </select>
        </Campo>
        {hayFiltros && (
          <button type="button" className="boton boton-texto" onClick={limpiar}>
            Limpiar filtros
          </button>
        )}
      </form>

      {carga.error ? (
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      ) : !resultados ? (
        <Cargando texto="Buscando mascotas…" />
      ) : resultados.contenido.length === 0 ? (
        <Vacio titulo="No encontramos mascotas con esos filtros">
          <p className="detalle-suave">Probá con menos filtros o volvé en unos días: los refugios publican seguido.</p>
          {hayFiltros && (
            <button type="button" className="boton" onClick={limpiar}>
              Limpiar filtros
            </button>
          )}
        </Vacio>
      ) : (
        <>
          <div className="resultados-cabecera">
            <span>{plural(resultados.totalElementos, 'mascota disponible', 'mascotas disponibles')}</span>
            {carga.cargando && <span className="ruedita" role="status" aria-label="Actualizando resultados" />}
          </div>
          <div className={`grilla-mascotas ${carga.cargando ? 'atenuado' : ''}`}>
            {resultados.contenido.map((mascota) => (
              <TarjetaMascota key={mascota.id} mascota={mascota} />
            ))}
          </div>
          <Paginacion
            pagina={resultados.pagina}
            totalPaginas={resultados.totalPaginas}
            alCambiar={(pagina) => {
              cambiar('pagina', pagina > 0 ? String(pagina) : '')
              window.scrollTo({ top: 0, behavior: 'smooth' })
            }}
          />
        </>
      )}
    </>
  )
}
