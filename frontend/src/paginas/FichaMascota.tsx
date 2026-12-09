// CU · Ver ficha de una mascota (pública). Desde acá el adoptante arranca la solicitud.
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { mascotas } from '../api/servicios'
import { ESPECIES, SEXOS, TAMANIOS, type EstadoMascota, type MascotaFicha } from '../api/tipos'
import { Aviso, Cargando, MensajeError, Volver } from '../componentes/Estados'
import { FotoMascota } from '../componentes/FotoMascota'
import { IconoCheck, IconoCruz } from '../componentes/Iconos'
import { InsigniaMascota } from '../componentes/Insignias'
import { useSesion } from '../sesion/sesion'
import { edad, fechaDeInstante, fechaLarga, segunSexo } from '../util/formato'
import { useCarga } from '../util/useCarga'

export default function FichaMascota() {
  const { id = '' } = useParams()
  // key: si se pasa de una ficha a otra, el estado (foto elegida) arranca de cero
  return <Ficha key={id} id={id} />
}

function Ficha({ id }: { id: string }) {
  const carga = useCarga(() => mascotas.ficha(id), [id])
  const [fotoElegida, setFotoElegida] = useState(0)

  if (carga.error) {
    return (
      <>
        <Volver a="/" texto="Volver al catálogo" />
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      </>
    )
  }
  if (!carga.datos) return <Cargando />

  const m = carga.datos
  return (
    <>
      <Volver a="/" texto="Volver al catálogo" />
      <div className="ficha">
        <div className="galeria">
          <FotoMascota url={m.fotos[fotoElegida] ?? m.fotos[0]} nombre={m.nombre} especie={m.especie} className="foto-grande" />
          {m.fotos.length > 1 && (
            <div className="miniaturas">
              {m.fotos.map((url, i) => (
                <button
                  key={`${i}-${url}`}
                  type="button"
                  className={`miniatura ${i === fotoElegida ? 'miniatura-elegida' : ''}`}
                  aria-label={`Ver foto ${i + 1} de ${m.fotos.length}`}
                  aria-pressed={i === fotoElegida}
                  onClick={() => setFotoElegida(i)}
                >
                  <FotoMascota url={url} nombre="" />
                </button>
              ))}
            </div>
          )}
        </div>

        <div className="ficha-info">
          <div>
            <div className="ficha-titulo">
              <h1>{m.nombre}</h1>
              <InsigniaMascota estado={m.estado} />
            </div>
            <p className="rasgos">
              {ESPECIES[m.especie]} · {m.raza ?? 'Sin raza definida'}
            </p>
          </div>

          <dl className="datos">
            <div>
              <dt>Sexo</dt>
              <dd>{SEXOS[m.sexo]}</dd>
            </div>
            <div>
              <dt>Tamaño</dt>
              <dd>{TAMANIOS[m.tamanio]}</dd>
            </div>
            <div>
              <dt>Edad</dt>
              <dd>{edad(m.edadAproxAnios)}</dd>
            </div>
            <div>
              <dt>Ubicación</dt>
              <dd>
                {m.localidad}, {m.provincia}
              </dd>
            </div>
          </dl>

          <ul className="salud" aria-label="Salud">
            <Salud si={m.castrado} texto={segunSexo(m.sexo, 'castrado', 'castrada')} />
            <Salud si={m.vacunado} texto={segunSexo(m.sexo, 'vacunado', 'vacunada')} />
            <Salud si={m.desparasitado} texto={segunSexo(m.sexo, 'desparasitado', 'desparasitada')} />
          </ul>

          <Llamado mascota={m} />

          <p className="detalle-suave">
            Publicado por <Link to={`/refugios/${m.refugio.id}`}>{m.refugio.razonSocial}</Link> el{' '}
            {fechaDeInstante(m.fechaPublicacion)}
            {m.fechaNacAprox && ` · Nació alrededor del ${fechaLarga(m.fechaNacAprox)}`}
          </p>
        </div>
      </div>

      {m.descripcion && (
        <section className="tarjeta">
          <h2>Sobre {m.nombre}</h2>
          <p className="texto-largo">{m.descripcion}</p>
        </section>
      )}
    </>
  )
}

function Salud({ si, texto }: { si: boolean; texto: string }) {
  return (
    <li className={si ? 'salud-si' : 'salud-no'}>
      {si ? <IconoCheck tamanio={16} /> : <IconoCruz tamanio={16} />}
      {si ? texto.charAt(0).toUpperCase() + texto.slice(1) : `No ${texto}`}
    </li>
  )
}

const NO_DISPONIBLE: Record<Exclude<EstadoMascota, 'DISPONIBLE'>, { titulo: string; texto: string }> = {
  RESERVADA: { titulo: 'Reservada', texto: 'El refugio ya aprobó una solicitud para esta mascota.' },
  ADOPTADA: { titulo: '¡Ya encontró una familia!', texto: 'Esta mascota fue adoptada.' },
  NO_DISPONIBLE: { titulo: 'Publicación dada de baja', texto: 'El refugio ya no la ofrece en adopción.' },
}

/** El botón principal de la ficha: cambia según quién la mira y el estado de la mascota */
function Llamado({ mascota }: { mascota: MascotaFicha }) {
  const { usuario } = useSesion()

  if (usuario?.rol === 'REFUGIO' && usuario.id === mascota.refugio.id) {
    return (
      <div className="acciones-formulario">
        <Link to={`/panel/mascotas/${mascota.id}/editar`} className="boton">
          Editar publicación
        </Link>
        <Link to={`/panel/solicitudes?mascota=${mascota.id}`} className="boton boton-secundario">
          Ver sus solicitudes
        </Link>
      </div>
    )
  }
  if (mascota.estado !== 'DISPONIBLE') {
    const aviso = NO_DISPONIBLE[mascota.estado]
    return (
      <Aviso tipo={mascota.estado === 'ADOPTADA' ? 'ok' : 'info'} titulo={aviso.titulo}>
        <p>{aviso.texto}</p>
      </Aviso>
    )
  }
  // Los refugios y la administración no adoptan
  if (usuario && usuario.rol !== 'ADOPTANTE') return null

  return (
    <div className="llamado">
      <Link to={`/mascotas/${mascota.id}/solicitar`} className="boton boton-grande">
        Quiero adoptar a {mascota.nombre}
      </Link>
      {!usuario && <p className="detalle-suave">Te vamos a pedir que ingreses o crees una cuenta de adoptante.</p>}
    </div>
  )
}
