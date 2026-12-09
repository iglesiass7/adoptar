// CU · Enviar una solicitud de adopción: el adoptante responde el cuestionario del refugio.
// El backend valida perfil completo, edad, duplicados, cupo de solicitudes activas y disponibilidad.
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useParams } from 'react-router'
import { cuenta, cuestionario, mascotas, solicitudes } from '../../api/servicios'
import { ESPECIES, SEXOS, TAMANIOS, type Pregunta } from '../../api/tipos'
import { Aviso, Cargando, MensajeError, TituloPagina, Volver } from '../../componentes/Estados'
import { FotoMascota } from '../../componentes/FotoMascota'
import { BotonEnviar, Campo, Grupo, Opciones } from '../../componentes/Formulario'
import { si404, useCarga, useEnvio } from '../../util/useCarga'

export default function Solicitar() {
  const { id = '' } = useParams()
  return <FormSolicitud key={id} id={id} />
}

function FormSolicitud({ id }: { id: string }) {
  const navegar = useNavigate()
  const carga = useCarga(async () => {
    const mascota = await mascotas.ficha(id)
    const [perfil, preguntas] = await Promise.all([
      cuenta.verPerfil().catch(si404(null)),
      cuestionario.delRefugio(mascota.refugio.id),
    ])
    return { mascota, perfil, preguntas: [...preguntas].sort((a, b) => a.orden - b.orden) }
  }, [id])
  const [respuestas, setRespuestas] = useState<Record<number, string>>({})
  const [faltan, setFaltan] = useState<number[]>([])
  const { enviando, error, enviar } = useEnvio()

  const volver = <Volver a={`/mascotas/${id}`} texto="Volver a la ficha" />
  if (carga.error) {
    return (
      <>
        {volver}
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      </>
    )
  }
  if (!carga.datos) return <Cargando />

  const { mascota, perfil, preguntas } = carga.datos
  const respuesta = (pregunta: Pregunta) => (respuestas[pregunta.id] ?? '').trim()

  function responder(pregunta: Pregunta, valor: string) {
    setRespuestas((actuales) => ({ ...actuales, [pregunta.id]: valor }))
    setFaltan((actuales) => actuales.filter((idPregunta) => idPregunta !== pregunta.id))
  }

  async function alEnviar(e: FormEvent) {
    e.preventDefault()
    const sinResponder = preguntas.filter((p) => p.obligatoria && !respuesta(p)).map((p) => p.id)
    if (sinResponder.length > 0) {
      setFaltan(sinResponder)
      return
    }
    await enviar(async () => {
      const enviada = await solicitudes.enviar({
        mascotaId: mascota.id,
        // Las opcionales que quedaron vacías no se mandan
        respuestas: preguntas.filter((p) => respuesta(p)).map((p) => ({ preguntaId: p.id, valor: respuesta(p) })),
      })
      navegar(`/solicitudes/${enviada.id}`, { replace: true, state: { recienEnviada: true } })
    })
  }

  return (
    <div className="mediano">
      {volver}
      <TituloPagina titulo={`Quiero adoptar a ${mascota.nombre}`} bajada={`Solicitud para ${mascota.refugio.razonSocial}`} />

      <section className="tarjeta resumen-mascota">
        <FotoMascota url={mascota.fotos[0]} nombre={mascota.nombre} especie={mascota.especie} />
        <div>
          <h2>{mascota.nombre}</h2>
          <p className="detalle-suave">
            {ESPECIES[mascota.especie]} · {SEXOS[mascota.sexo]} · {TAMANIOS[mascota.tamanio]} · {mascota.localidad},{' '}
            {mascota.provincia}
          </p>
        </div>
      </section>

      {mascota.estado !== 'DISPONIBLE' ? (
        <Aviso tipo="info" titulo="Esta mascota ya no recibe solicitudes">
          <Link to="/">Ver otras mascotas</Link>
        </Aviso>
      ) : !perfil ? (
        <Aviso tipo="aviso" titulo="Primero completá tu perfil">
          <p>
            El refugio necesita conocer tu situación (vivienda, patio, otras mascotas) y el sistema la usa para calcular
            la compatibilidad.
          </p>
          <Link to="/perfil" state={{ volver: `/mascotas/${id}/solicitar` }} className="boton">
            Completar mi perfil
          </Link>
        </Aviso>
      ) : (
        <section className="tarjeta">
          <form className="formulario" onSubmit={alEnviar} noValidate>
            <h2>Cuestionario del refugio</h2>
            {preguntas.length === 0 && (
              <p className="detalle-suave">El refugio no tiene preguntas: podés enviar la solicitud directamente.</p>
            )}
            {preguntas.map((pregunta) => (
              <CampoPregunta
                key={pregunta.id}
                pregunta={pregunta}
                valor={respuestas[pregunta.id] ?? ''}
                falta={faltan.includes(pregunta.id)}
                alCambiar={(valor) => responder(pregunta, valor)}
              />
            ))}
            {faltan.length > 0 && <Aviso tipo="error">Faltan responder preguntas obligatorias.</Aviso>}
            <MensajeError error={error} />
            <div className="acciones-formulario">
              <BotonEnviar enviando={enviando} textoEnviando="Enviando…">
                Enviar solicitud
              </BotonEnviar>
              <span className="detalle-suave">Podés tener hasta 3 solicitudes en curso a la vez.</span>
            </div>
          </form>
        </section>
      )}
    </div>
  )
}

function CampoPregunta({
  pregunta,
  valor,
  falta,
  alCambiar,
}: {
  pregunta: Pregunta
  valor: string
  falta: boolean
  alCambiar: (valor: string) => void
}) {
  const error = falta ? 'Esta pregunta es obligatoria' : undefined

  if (pregunta.tipo === 'SI_NO') {
    return (
      <Grupo etiqueta={pregunta.texto} obligatorio={pregunta.obligatoria} error={error}>
        <Opciones<'SI' | 'NO'>
          nombre={`pregunta-${pregunta.id}`}
          valor={valor === 'SI' || valor === 'NO' ? valor : ''}
          opciones={[
            { valor: 'SI', texto: 'Sí' },
            { valor: 'NO', texto: 'No' },
          ]}
          alCambiar={alCambiar}
        />
      </Grupo>
    )
  }
  if (pregunta.tipo === 'NUMERO') {
    return (
      <Campo etiqueta={pregunta.texto} obligatorio={pregunta.obligatoria} error={error}>
        <input type="number" inputMode="decimal" min={0} step="any" value={valor} onChange={(e) => alCambiar(e.target.value)} />
      </Campo>
    )
  }
  return (
    <Campo etiqueta={pregunta.texto} obligatorio={pregunta.obligatoria} error={error}>
      <textarea rows={3} value={valor} onChange={(e) => alCambiar(e.target.value)} />
    </Campo>
  )
}
