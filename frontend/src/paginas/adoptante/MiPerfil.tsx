// CU · Completar el perfil de adoptante. Es obligatorio para enviar solicitudes (regla 4)
// y el sistema lo usa para calcular la compatibilidad con cada mascota.
import { useState, type FormEvent } from 'react'
import { Link, useLocation, useNavigate } from 'react-router'
import { cuenta } from '../../api/servicios'
import { PROVINCIAS, VIVIENDAS, type PerfilAdoptante, type TipoVivienda } from '../../api/tipos'
import { Aviso, Cargando, MensajeError, TituloPagina } from '../../componentes/Estados'
import { BotonEnviar, Campo, Casilla, Grupo } from '../../componentes/Formulario'
import { hoyISO } from '../../util/formato'
import { si404, useCarga, useEnvio } from '../../util/useCarga'

/** Lo que puede mandar otra pantalla al traer al usuario acá */
interface EstadoPerfil {
  /** Recién se registró */
  bienvenida?: boolean
  /** Venía de enviar una solicitud: después de guardar, volver ahí */
  volver?: string
}

export default function MiPerfil() {
  // Si todavía no completó el perfil, la API responde 404: arrancamos con el formulario vacío
  const carga = useCarga(() => cuenta.verPerfil().catch(si404(null)), [])

  if (carga.error) return <MensajeError error={carga.error} reintentar={carga.recargar} />
  if (carga.datos === undefined) return <Cargando />
  return <FormPerfil perfil={carga.datos} />
}

function FormPerfil({ perfil }: { perfil: PerfilAdoptante | null }) {
  const estado = useLocation().state as EstadoPerfil | null
  const navegar = useNavigate()
  const [datos, setDatos] = useState({
    fechaNacimiento: perfil?.fechaNacimiento ?? '',
    provincia: perfil?.provincia ?? '',
    localidad: perfil?.localidad ?? '',
    tipoVivienda: (perfil?.tipoVivienda ?? '') as TipoVivienda | '',
    tienePatio: perfil?.tienePatio ?? false,
    otrasMascotas: perfil?.otrasMascotas ?? false,
  })
  const [guardado, setGuardado] = useState(false)
  const { enviando, error, errores, enviar } = useEnvio()

  async function alEnviar(e: FormEvent) {
    e.preventDefault()
    setGuardado(false)
    await enviar(async () => {
      await cuenta.guardarPerfil({
        ...datos,
        localidad: datos.localidad.trim(),
        tipoVivienda: datos.tipoVivienda as TipoVivienda,
      })
      if (estado?.volver) navegar(estado.volver, { replace: true })
      else setGuardado(true)
    })
  }

  return (
    <div className="mediano">
      <TituloPagina
        titulo="Mi perfil de adoptante"
        bajada="Con estos datos el refugio conoce tu situación y el sistema calcula la compatibilidad con cada mascota."
      />

      {estado?.bienvenida && (
        <Aviso tipo="ok" titulo="¡Te damos la bienvenida a AdoptAR!">
          Completá tu perfil para poder enviar solicitudes de adopción.
        </Aviso>
      )}
      {estado?.volver && (
        <Aviso tipo="info">Completá tu perfil y te llevamos de vuelta a la solicitud.</Aviso>
      )}
      {!perfil && !estado?.bienvenida && !estado?.volver && (
        <Aviso tipo="aviso" titulo="Todavía no completaste tu perfil">
          Lo necesitás para enviar solicitudes.
        </Aviso>
      )}
      {guardado && (
        <Aviso tipo="ok" titulo="Guardamos tu perfil">
          <Link to="/">Ver mascotas en adopción</Link>
        </Aviso>
      )}

      <section className="tarjeta">
        <form className="formulario" onSubmit={alEnviar}>
          <MensajeError error={error} />
          <Campo
            etiqueta="Fecha de nacimiento"
            obligatorio
            error={errores.fechaNacimiento}
            ayuda="Para adoptar tenés que ser mayor de 18 años."
          >
            <input
              type="date"
              required
              max={hoyISO()}
              value={datos.fechaNacimiento}
              onChange={(e) => setDatos({ ...datos, fechaNacimiento: e.target.value })}
            />
          </Campo>
          <div className="fila-campos">
            <Campo etiqueta="Provincia" obligatorio error={errores.provincia}>
              <select required value={datos.provincia} onChange={(e) => setDatos({ ...datos, provincia: e.target.value })}>
                <option value="">Elegí una</option>
                {PROVINCIAS.map((nombre) => (
                  <option key={nombre}>{nombre}</option>
                ))}
              </select>
            </Campo>
            <Campo etiqueta="Localidad" obligatorio error={errores.localidad}>
              <input
                required
                maxLength={80}
                value={datos.localidad}
                onChange={(e) => setDatos({ ...datos, localidad: e.target.value })}
              />
            </Campo>
          </div>
          <Campo etiqueta="Tipo de vivienda" obligatorio error={errores.tipoVivienda}>
            <select
              required
              value={datos.tipoVivienda}
              onChange={(e) => setDatos({ ...datos, tipoVivienda: e.target.value as TipoVivienda })}
            >
              <option value="">Elegí una</option>
              {Object.entries(VIVIENDAS).map(([valor, texto]) => (
                <option key={valor} value={valor}>
                  {texto}
                </option>
              ))}
            </select>
          </Campo>
          <Grupo etiqueta="Tu casa">
            <div className="casillas">
              <Casilla
                etiqueta="Tengo patio"
                marcada={datos.tienePatio}
                alCambiar={(tienePatio) => setDatos({ ...datos, tienePatio })}
              />
              <Casilla
                etiqueta="Tengo otras mascotas"
                marcada={datos.otrasMascotas}
                alCambiar={(otrasMascotas) => setDatos({ ...datos, otrasMascotas })}
              />
            </div>
          </Grupo>
          <div className="acciones-formulario">
            <BotonEnviar enviando={enviando}>{estado?.volver ? 'Guardar y seguir con la solicitud' : 'Guardar perfil'}</BotonEnviar>
          </div>
        </form>
      </section>
    </div>
  )
}
