// CU · Publicar una mascota y editar su publicación (solo refugios verificados, regla 11).
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { mascotas, refugios } from '../../api/servicios'
import {
  ESPECIES,
  PROVINCIAS,
  SEXOS,
  TAMANIOS,
  type DatosMascota,
  type Especie,
  type MascotaFicha,
  type Refugio,
  type Sexo,
  type Tamanio,
} from '../../api/tipos'
import { Aviso, Cargando, MensajeError, TituloPagina, Vacio, Volver } from '../../componentes/Estados'
import { FotoMascota } from '../../componentes/FotoMascota'
import { BotonEnviar, Campo, Casilla, Grupo } from '../../componentes/Formulario'
import { IconoMas, IconoTacho } from '../../componentes/Iconos'
import { useSesion } from '../../sesion/sesion'
import { hoyISO } from '../../util/formato'
import { useCarga, useEnvio } from '../../util/useCarga'

const MAX_FOTOS = 10

/** Nueva publicación: antes se controla que el refugio esté verificado y se toma su ubicación */
export function NuevaMascota() {
  const carga = useCarga(() => refugios.miPerfil(), [])

  if (carga.error) return <MensajeError error={carga.error} reintentar={carga.recargar} />
  if (!carga.datos) return <Cargando />
  if (carga.datos.estadoVerificacion !== 'VERIFICADO') {
    return (
      <>
        <Volver a="/panel" texto="Volver al panel" />
        <Aviso tipo="aviso" titulo="Todavía no podés publicar mascotas">
          La administración tiene que verificar tu refugio primero.
        </Aviso>
      </>
    )
  }
  return <FormMascota refugio={carga.datos} />
}

/** Edición: se trae la ficha y se controla que sea de este refugio */
export function EditarMascota() {
  const { id = '' } = useParams()
  return <CargarParaEditar key={id} id={id} />
}

function CargarParaEditar({ id }: { id: string }) {
  const { usuario } = useSesion()
  const carga = useCarga(() => mascotas.ficha(id), [id])

  if (carga.error) return <MensajeError error={carga.error} reintentar={carga.recargar} />
  if (!carga.datos) return <Cargando />
  if (carga.datos.refugio.id !== usuario?.id) {
    return (
      <Vacio titulo="Esta mascota la publicó otro refugio">
        <Link to="/panel" className="boton">
          Volver al panel
        </Link>
      </Vacio>
    )
  }
  return <FormMascota mascota={carga.datos} />
}

/** Igual que DatosMascota, pero los selectores pueden estar sin elegir mientras se completa */
type Formulario = Omit<DatosMascota, 'especie' | 'sexo' | 'tamanio' | 'fechaNacAprox'> & {
  especie: Especie | ''
  sexo: Sexo | ''
  tamanio: Tamanio | ''
  fechaNacAprox: string
}

function desdeFicha(m: MascotaFicha): Formulario {
  return {
    nombre: m.nombre,
    especie: m.especie,
    raza: m.raza ?? '',
    sexo: m.sexo,
    tamanio: m.tamanio,
    fechaNacAprox: m.fechaNacAprox ?? '',
    castrado: m.castrado,
    vacunado: m.vacunado,
    desparasitado: m.desparasitado,
    descripcion: m.descripcion ?? '',
    provincia: m.provincia,
    localidad: m.localidad,
    fotos: m.fotos.length > 0 ? m.fotos : [''],
  }
}

function vacio(refugio?: Refugio): Formulario {
  return {
    nombre: '',
    especie: '',
    raza: '',
    sexo: '',
    tamanio: '',
    fechaNacAprox: '',
    castrado: false,
    vacunado: false,
    desparasitado: false,
    descripcion: '',
    // Por defecto la mascota está donde está el refugio (se puede cambiar si está en un hogar de tránsito)
    provincia: refugio?.provincia ?? '',
    localidad: refugio?.localidad ?? '',
    fotos: [''],
  }
}

/** Solo se muestra la vista previa cuando el texto ya parece una dirección completa */
const pareceUrl = (texto: string) => /^https?:\/\/[^\s/]+\.[^\s/]+\/\S+/.test(texto.trim())

function FormMascota({ mascota, refugio }: { mascota?: MascotaFicha; refugio?: Refugio }) {
  const navegar = useNavigate()
  const [datos, setDatos] = useState<Formulario>(() => (mascota ? desdeFicha(mascota) : vacio(refugio)))
  const { enviando, error, errores, enviar } = useEnvio()

  const cambiar = <K extends keyof Formulario>(campo: K, valor: Formulario[K]) =>
    setDatos((actuales) => ({ ...actuales, [campo]: valor }))

  const cambiarFoto = (indice: number, url: string) =>
    cambiar(
      'fotos',
      datos.fotos.map((actual, i) => (i === indice ? url : actual)),
    )

  async function alEnviar(e: FormEvent) {
    e.preventDefault()
    await enviar(async () => {
      const cuerpo: DatosMascota = {
        ...datos,
        nombre: datos.nombre.trim(),
        raza: datos.raza.trim(),
        especie: datos.especie as Especie,
        sexo: datos.sexo as Sexo,
        tamanio: datos.tamanio as Tamanio,
        fechaNacAprox: datos.fechaNacAprox || null,
        descripcion: datos.descripcion.trim(),
        localidad: datos.localidad.trim(),
        fotos: datos.fotos.map((url) => url.trim()).filter(Boolean),
      }
      const guardada = mascota ? await mascotas.editar(mascota.id, cuerpo) : await mascotas.publicar(cuerpo)
      navegar('/panel', {
        state: {
          aviso: mascota
            ? `Guardamos los cambios de ${guardada.nombre}.`
            : `Publicaste a ${guardada.nombre}: ya aparece en el catálogo.`,
        },
      })
    })
  }

  return (
    <div className="mediano">
      <Volver a="/panel" texto="Volver al panel" />
      <TituloPagina
        titulo={mascota ? `Editar a ${mascota.nombre}` : 'Publicar una mascota'}
        bajada={mascota ? undefined : 'Completá la ficha: es lo que van a ver los adoptantes en el catálogo.'}
      />

      <section className="tarjeta">
        <form className="formulario" onSubmit={alEnviar}>
          <MensajeError error={error} />

          <h2>Datos básicos</h2>
          <div className="fila-campos">
            <Campo etiqueta="Nombre" obligatorio error={errores.nombre}>
              <input required maxLength={80} value={datos.nombre} onChange={(e) => cambiar('nombre', e.target.value)} />
            </Campo>
            <Campo etiqueta="Especie" obligatorio error={errores.especie}>
              <select required value={datos.especie} onChange={(e) => cambiar('especie', e.target.value as Especie)}>
                <option value="">Elegí una</option>
                {Object.entries(ESPECIES).map(([valor, texto]) => (
                  <option key={valor} value={valor}>
                    {texto}
                  </option>
                ))}
              </select>
            </Campo>
          </div>
          <div className="fila-campos">
            <Campo etiqueta="Sexo" obligatorio error={errores.sexo}>
              <select required value={datos.sexo} onChange={(e) => cambiar('sexo', e.target.value as Sexo)}>
                <option value="">Elegí uno</option>
                {Object.entries(SEXOS).map(([valor, texto]) => (
                  <option key={valor} value={valor}>
                    {texto}
                  </option>
                ))}
              </select>
            </Campo>
            <Campo etiqueta="Tamaño" obligatorio error={errores.tamanio}>
              <select required value={datos.tamanio} onChange={(e) => cambiar('tamanio', e.target.value as Tamanio)}>
                <option value="">Elegí uno</option>
                {Object.entries(TAMANIOS).map(([valor, texto]) => (
                  <option key={valor} value={valor}>
                    {texto}
                  </option>
                ))}
              </select>
            </Campo>
          </div>
          <div className="fila-campos">
            <Campo etiqueta="Raza" error={errores.raza} ayuda="Opcional. Si es mestiza, ponelo así.">
              <input maxLength={80} value={datos.raza} onChange={(e) => cambiar('raza', e.target.value)} />
            </Campo>
            <Campo
              etiqueta="Fecha de nacimiento aproximada"
              error={errores.fechaNacAprox}
              ayuda="Opcional. Se usa para mostrar la edad."
            >
              <input
                type="date"
                max={hoyISO()}
                value={datos.fechaNacAprox}
                onChange={(e) => cambiar('fechaNacAprox', e.target.value)}
              />
            </Campo>
          </div>

          <Grupo etiqueta="Salud">
            <div className="casillas">
              <Casilla etiqueta="Castrado/a" marcada={datos.castrado} alCambiar={(v) => cambiar('castrado', v)} />
              <Casilla etiqueta="Vacunado/a" marcada={datos.vacunado} alCambiar={(v) => cambiar('vacunado', v)} />
              <Casilla
                etiqueta="Desparasitado/a"
                marcada={datos.desparasitado}
                alCambiar={(v) => cambiar('desparasitado', v)}
              />
            </div>
          </Grupo>

          <Campo
            etiqueta="Descripción"
            error={errores.descripcion}
            ayuda={`Carácter, con quién se lleva bien, qué necesita. ${datos.descripcion.length}/2000`}
          >
            <textarea
              rows={4}
              maxLength={2000}
              value={datos.descripcion}
              onChange={(e) => cambiar('descripcion', e.target.value)}
            />
          </Campo>

          <h2>Dónde está</h2>
          <div className="fila-campos">
            <Campo etiqueta="Provincia" error={errores.provincia}>
              <select value={datos.provincia} onChange={(e) => cambiar('provincia', e.target.value)}>
                <option value="">La del refugio</option>
                {PROVINCIAS.map((nombre) => (
                  <option key={nombre}>{nombre}</option>
                ))}
              </select>
            </Campo>
            <Campo
              etiqueta="Localidad"
              error={errores.localidad}
              ayuda="Si está en un hogar de tránsito, poné dónde está."
            >
              <input maxLength={80} value={datos.localidad} onChange={(e) => cambiar('localidad', e.target.value)} />
            </Campo>
          </div>

          <Grupo etiqueta="Fotos" obligatorio error={errores.fotos}>
            <p className="ayuda">
              Pegá el link (URL) de cada foto, hasta {MAX_FOTOS}. La primera es la que se ve en el catálogo.
            </p>
            <div className="fotos-editor">
              {datos.fotos.map((url, i) => (
                <div key={i} className="foto-fila">
                  <FotoMascota url={pareceUrl(url) ? url.trim() : null} nombre={`Vista previa de la foto ${i + 1}`} />
                  <Campo etiqueta={`Foto ${i + 1}`} error={errores[`fotos[${i}]`]} className="etiqueta-oculta">
                    <input
                      type="url"
                      placeholder="https://…"
                      required={i === 0}
                      maxLength={500}
                      value={url}
                      onChange={(e) => cambiarFoto(i, e.target.value)}
                    />
                  </Campo>
                  {datos.fotos.length > 1 && (
                    <button
                      type="button"
                      className="boton-icono peligro"
                      aria-label={`Quitar la foto ${i + 1}`}
                      title="Quitar"
                      onClick={() =>
                        cambiar(
                          'fotos',
                          datos.fotos.filter((_, j) => j !== i),
                        )
                      }
                    >
                      <IconoTacho tamanio={18} />
                    </button>
                  )}
                </div>
              ))}
            </div>
            {datos.fotos.length < MAX_FOTOS && (
              <div>
                <button
                  type="button"
                  className="boton boton-texto boton-chico"
                  onClick={() => cambiar('fotos', [...datos.fotos, ''])}
                >
                  <IconoMas tamanio={16} />
                  Agregar otra foto
                </button>
              </div>
            )}
          </Grupo>

          <div className="acciones-formulario">
            <BotonEnviar enviando={enviando}>{mascota ? 'Guardar cambios' : 'Publicar'}</BotonEnviar>
            <Link to="/panel" className="boton boton-texto">
              Cancelar
            </Link>
          </div>
        </form>
      </section>
    </div>
  )
}
