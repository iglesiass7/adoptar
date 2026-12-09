// CU · Ver el detalle de una solicitud y avanzarla.
// El adoptante ve en qué etapa está y puede cancelarla; el refugio la revisa, agenda la entrevista,
// registra el resultado, la aprueba o rechaza y, al final, registra la entrega de la mascota.
import { useState, type FormEvent } from 'react'
import { Link, useLocation, useParams } from 'react-router'
import { solicitudes } from '../api/servicios'
import {
  MODALIDADES,
  RESULTADOS,
  SOLICITUD_ACTIVA,
  type Compatibilidad,
  type EstadoSolicitud,
  type ModalidadEntrevista,
  type ResultadoEntrevista,
  type SolicitudDetalle,
} from '../api/tipos'
import { Aviso, Cargando, MensajeError, Volver } from '../componentes/Estados'
import { BotonConfirmar, BotonEnviar, Campo, Grupo, Opciones } from '../componentes/Formulario'
import { IconoCheck } from '../componentes/Iconos'
import { Insignia, InsigniaSolicitud } from '../componentes/Insignias'
import { useSesion } from '../sesion/sesion'
import { ahoraLocalISO, fechaHora, fechaLarga, hoyISO } from '../util/formato'
import { useCarga, useEnvio } from '../util/useCarga'

export default function DetalleSolicitud() {
  const { id = '' } = useParams()
  return <Detalle key={id} id={id} />
}

function Detalle({ id }: { id: string }) {
  const { usuario } = useSesion()
  const estadoNavegacion = useLocation().state as { recienEnviada?: boolean } | null
  const carga = useCarga(() => solicitudes.detalle(id), [id])
  const esRefugio = usuario?.rol === 'REFUGIO'

  const volver = esRefugio ? (
    <Volver a="/panel/solicitudes" texto="Volver a solicitudes recibidas" />
  ) : (
    <Volver a="/mis-solicitudes" texto="Volver a mis solicitudes" />
  )

  if (carga.error) {
    return (
      <>
        {volver}
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      </>
    )
  }
  if (!carga.datos) return <Cargando />

  const s = carga.datos
  return (
    <>
      {volver}
      {estadoNavegacion?.recienEnviada && s.estado === 'ENVIADA' && (
        <Aviso tipo="ok" titulo="¡Listo! Enviaste tu solicitud">
          El refugio la va a revisar. Cada vez que cambie de estado te avisamos en Notificaciones.
        </Aviso>
      )}

      <header className="titulo-pagina">
        <div>
          <p className="sobretitulo">Solicitud #{s.id}</p>
          <h1>
            {esRefugio ? `${s.adoptante.nombre} quiere adoptar a ` : 'Adopción de '}
            <Link to={`/mascotas/${s.mascotaId}`}>{s.nombreMascota}</Link>
          </h1>
          <p className="bajada">
            Enviada el {fechaHora(s.createdAt)}
            {s.fechaDecision && ` · Decisión del ${fechaHora(s.fechaDecision)}`}
          </p>
        </div>
        <InsigniaSolicitud estado={s.estado} />
      </header>

      <Progreso solicitud={s} />

      <div className="columnas">
        <div className="pila">
          {s.estado === 'RECHAZADA' && (
            <Aviso tipo="error" titulo="Solicitud rechazada">
              {s.motivoRechazo && <p>Motivo: {s.motivoRechazo}</p>}
            </Aviso>
          )}
          {s.estado === 'CANCELADA' && <Aviso tipo="info" titulo="Solicitud cancelada" />}
          {s.estado === 'EXPIRADA' && (
            <Aviso tipo="info" titulo="Solicitud vencida">
              Pasaron 30 días sin que el refugio la revisara.
            </Aviso>
          )}

          {s.adopcion && (
            <section className="tarjeta">
              <h2>Adopción concretada</h2>
              <dl className="datos-lista">
                <dt>Entrega</dt>
                <dd>{fechaLarga(s.adopcion.fechaEntrega)}</dd>
                {s.adopcion.observaciones && (
                  <>
                    <dt>Observaciones</dt>
                    <dd className="texto-largo">{s.adopcion.observaciones}</dd>
                  </>
                )}
              </dl>
            </section>
          )}

          {s.entrevista && <TarjetaEntrevista entrevista={s.entrevista} />}

          <section className="tarjeta">
            <h2>Respuestas del cuestionario</h2>
            {s.respuestas.length === 0 ? (
              <p className="detalle-suave">El refugio no tenía preguntas cuando se envió la solicitud.</p>
            ) : (
              <dl className="respuestas">
                {s.respuestas.map((r) => (
                  <div key={r.preguntaId}>
                    <dt>{r.preguntaTexto}</dt>
                    <dd>{r.tipo === 'SI_NO' ? (r.valor === 'SI' ? 'Sí' : 'No') : r.valor}</dd>
                  </div>
                ))}
              </dl>
            )}
          </section>
        </div>

        <aside className="pila columna-lateral">
          <Acciones solicitud={s} esRefugio={esRefugio} alActualizar={(nueva) => carga.cambiarDatos(() => nueva)} />
          {esRefugio && (
            <section className="tarjeta">
              <h2>Contacto del adoptante</h2>
              <div className="contacto">
                <strong>{s.adoptante.nombre}</strong>
                <a href={`mailto:${s.adoptante.email}`}>{s.adoptante.email}</a>
                {s.adoptante.telefono && <a href={`tel:${s.adoptante.telefono}`}>{s.adoptante.telefono}</a>}
              </div>
            </section>
          )}
          {s.compatibilidad && <TarjetaCompatibilidad compatibilidad={s.compatibilidad} />}
        </aside>
      </div>
    </>
  )
}

// ---- Avance ------------------------------------------------------------------
const PASOS: { estado: EstadoSolicitud; texto: string }[] = [
  { estado: 'ENVIADA', texto: 'Enviada' },
  { estado: 'EN_REVISION', texto: 'En revisión' },
  { estado: 'ENTREVISTA', texto: 'Entrevista' },
  { estado: 'APROBADA', texto: 'Aprobada' },
  { estado: 'COMPLETADA', texto: 'Adopción' },
]

function Progreso({ solicitud }: { solicitud: SolicitudDetalle }) {
  const actual = PASOS.findIndex((paso) => paso.estado === solicitud.estado)
  // Rechazada, cancelada o vencida: no hay camino que mostrar, lo explica el aviso
  if (actual === -1) return null
  const terminada = solicitud.estado === 'COMPLETADA'

  return (
    <ol className="progreso" aria-label="Avance de la solicitud">
      {PASOS.map((paso, i) => {
        const hecho = i < actual || terminada
        // La entrevista es opcional: se puede aprobar directo desde "En revisión"
        const salteado = hecho && paso.estado === 'ENTREVISTA' && !solicitud.entrevista
        const clase = salteado ? 'paso-salteado' : hecho ? 'paso-hecho' : i === actual ? 'paso-actual' : ''
        return (
          <li key={paso.estado} className={`paso ${clase}`} aria-current={i === actual && !terminada ? 'step' : undefined}>
            <span className="paso-punto">{hecho && !salteado ? <IconoCheck tamanio={14} /> : i + 1}</span>
            {paso.texto}
            {salteado && <span className="oculto-visual"> (no hizo falta)</span>}
          </li>
        )
      })}
    </ol>
  )
}

// ---- Tarjetas de información ------------------------------------------------------
function TarjetaEntrevista({ entrevista }: { entrevista: NonNullable<SolicitudDetalle['entrevista']> }) {
  return (
    <section className="tarjeta">
      <div className="entre encabezado-tarjeta">
        <h2>Entrevista</h2>
        {entrevista.resultado ? (
          <Insignia color={entrevista.resultado === 'FAVORABLE' ? 'ok' : 'error'} texto={RESULTADOS[entrevista.resultado]} />
        ) : (
          <Insignia color="aviso" texto="Sin resultado todavía" />
        )}
      </div>
      <dl className="datos-lista">
        <dt>Fecha</dt>
        <dd>{fechaHora(entrevista.fecha)}</dd>
        <dt>Modalidad</dt>
        <dd>{MODALIDADES[entrevista.modalidad]}</dd>
        {entrevista.notas && (
          <>
            <dt>Notas</dt>
            <dd className="texto-largo">{entrevista.notas}</dd>
          </>
        )}
      </dl>
    </section>
  )
}

function TarjetaCompatibilidad({ compatibilidad: c }: { compatibilidad: Compatibilidad }) {
  return (
    <section className="tarjeta">
      <h2>Compatibilidad</h2>
      <div className="compatibilidad-total">
        <strong>{c.porcentaje}%</strong>
        <span className="detalle-suave">
          {c.puntajeTotal} de {c.puntajeMaximo} puntos
        </span>
      </div>
      <div className="barra" role="img" aria-label={`Compatibilidad del ${c.porcentaje}%`}>
        <span style={{ width: `${c.porcentaje}%` }} />
      </div>
      <ul className="criterios">
        {c.criterios.map((criterio) => (
          <li key={criterio.nombre}>
            <div className="criterio-cabecera">
              <span>{criterio.nombre}</span>
              <span>
                {criterio.puntaje}/{criterio.maximo}
              </span>
            </div>
            <div className="barra" aria-hidden="true">
              <span style={{ width: `${criterio.maximo ? (criterio.puntaje / criterio.maximo) * 100 : 0}%` }} />
            </div>
            {criterio.observacion && <p className="detalle-suave">{criterio.observacion}</p>}
          </li>
        ))}
      </ul>
      <p className="detalle-suave" style={{ marginTop: 14 }}>
        Es orientativa: sale del perfil del adoptante y los datos de la mascota.
      </p>
    </section>
  )
}

// ---- Acciones según rol y estado -------------------------------------------------------
type FormularioAbierto = 'entrevista' | 'resultado' | 'rechazo' | 'entrega' | null

function Acciones({
  solicitud: s,
  esRefugio,
  alActualizar,
}: {
  solicitud: SolicitudDetalle
  esRefugio: boolean
  alActualizar: (nueva: SolicitudDetalle) => void
}) {
  const { enviando, error, enviar } = useEnvio()
  const [abierto, setAbierto] = useState<FormularioAbierto>(null)

  if (!SOLICITUD_ACTIVA.includes(s.estado)) return null

  /** Llama a la API y muestra la solicitud como quedó */
  const ejecutar = (accion: () => Promise<SolicitudDetalle>) =>
    enviar(async () => {
      alActualizar(await accion())
      setAbierto(null)
    })

  if (!esRefugio) {
    return (
      <section className="tarjeta">
        <h2>¿Cambiaste de idea?</h2>
        <p className="detalle-suave">Podés cancelar la solicitud mientras siga en curso. Le avisamos al refugio.</p>
        <MensajeError error={error} />
        <div style={{ marginTop: 12 }}>
          <BotonConfirmar
            texto="Cancelar solicitud"
            pregunta="¿Cancelar la solicitud?"
            confirmar="Sí, cancelar"
            peligro
            deshabilitado={enviando}
            alConfirmar={() => ejecutar(() => solicitudes.cancelar(s.id))}
          />
        </div>
      </section>
    )
  }

  const e = s.estado
  const faltaResultado = e === 'ENTREVISTA' && s.entrevista !== null && s.entrevista.resultado === null
  const cerrar = () => setAbierto(null)

  return (
    <section className="tarjeta">
      <h2>Próximo paso</h2>
      <p className="detalle-suave">{textoDelPaso(s)}</p>
      <div className="pila" style={{ marginTop: 14 }}>
        <MensajeError error={error} />

        {abierto === 'entrevista' && (
          <FormEntrevista
            enviando={enviando}
            alCancelar={cerrar}
            alEnviar={(datos) => ejecutar(() => solicitudes.agendarEntrevista(s.id, datos))}
          />
        )}
        {abierto === 'resultado' && (
          <FormResultado
            enviando={enviando}
            alCancelar={cerrar}
            alEnviar={(datos) => ejecutar(() => solicitudes.registrarResultado(s.id, datos))}
          />
        )}
        {abierto === 'rechazo' && (
          <FormRechazo
            enviando={enviando}
            alCancelar={cerrar}
            alEnviar={(motivo) => ejecutar(() => solicitudes.rechazar(s.id, motivo))}
          />
        )}
        {abierto === 'entrega' && (
          <FormEntrega
            enviando={enviando}
            alCancelar={cerrar}
            alEnviar={(datos) => ejecutar(() => solicitudes.entregar(s.id, datos))}
          />
        )}

        {abierto === null && (
          <>
            {e === 'ENVIADA' && (
              <button type="button" className="boton" disabled={enviando} onClick={() => ejecutar(() => solicitudes.revisar(s.id))}>
                Tomar en revisión
              </button>
            )}
            {e === 'EN_REVISION' && (
              <button type="button" className="boton" onClick={() => setAbierto('entrevista')}>
                Agendar entrevista
              </button>
            )}
            {faltaResultado && (
              <button type="button" className="boton" onClick={() => setAbierto('resultado')}>
                Registrar resultado de la entrevista
              </button>
            )}
            {(e === 'EN_REVISION' || e === 'ENTREVISTA') && (
              <BotonConfirmar
                texto="Aprobar solicitud"
                pregunta="La mascota queda reservada y se rechazan las demás solicitudes activas por ella. ¿Aprobar?"
                confirmar="Sí, aprobar"
                deshabilitado={enviando}
                alConfirmar={() => ejecutar(() => solicitudes.aprobar(s.id))}
              />
            )}
            {e === 'APROBADA' && (
              <button type="button" className="boton" onClick={() => setAbierto('entrega')}>
                Registrar entrega
              </button>
            )}
            {e === 'APROBADA' ? (
              <BotonConfirmar
                texto="Cancelar la adopción"
                pregunta="La mascota vuelve a quedar disponible. ¿Cancelar?"
                confirmar="Sí, cancelar"
                peligro
                deshabilitado={enviando}
                alConfirmar={() => ejecutar(() => solicitudes.cancelar(s.id))}
              />
            ) : (
              <button type="button" className="boton boton-peligro-suave" onClick={() => setAbierto('rechazo')}>
                Rechazar solicitud
              </button>
            )}
          </>
        )}
      </div>
    </section>
  )
}

function textoDelPaso(s: SolicitudDetalle): string {
  switch (s.estado) {
    case 'ENVIADA':
      return 'Es nueva. Tomala en revisión para que el adoptante sepa que la estás mirando.'
    case 'EN_REVISION':
      return 'Podés coordinar una entrevista con el adoptante, o aprobarla o rechazarla directamente.'
    case 'ENTREVISTA':
      return s.entrevista?.resultado
        ? 'Ya registraste cómo salió la entrevista: aprobá o rechazá la solicitud.'
        : 'Después de la entrevista, registrá cómo salió y decidí si la aprobás.'
    case 'APROBADA':
      return 'La mascota está reservada. Cuando se la entregues al adoptante, registrá la entrega.'
    default:
      return ''
  }
}

// ---- Formularios de cada acción ---------------------------------------------------------
interface PropsFormulario<T> {
  enviando: boolean
  alEnviar: (datos: T) => void
  alCancelar: () => void
}

function BotonesFormulario({ enviando, texto, alCancelar }: { enviando: boolean; texto: string; alCancelar: () => void }) {
  return (
    <div className="acciones-formulario">
      <BotonEnviar enviando={enviando}>{texto}</BotonEnviar>
      <button type="button" className="boton boton-texto" onClick={alCancelar}>
        Volver
      </button>
    </div>
  )
}

function FormEntrevista({
  enviando,
  alEnviar,
  alCancelar,
}: PropsFormulario<{ fecha: string; modalidad: ModalidadEntrevista; notas?: string }>) {
  const [fecha, setFecha] = useState('')
  const [modalidad, setModalidad] = useState<ModalidadEntrevista>('PRESENCIAL')
  const [notas, setNotas] = useState('')

  function enviar(e: FormEvent) {
    e.preventDefault()
    // El input da la hora local; el backend espera un instante (UTC)
    alEnviar({ fecha: new Date(fecha).toISOString(), modalidad, notas: notas.trim() || undefined })
  }

  return (
    <form className="formulario" onSubmit={enviar}>
      <Campo etiqueta="Fecha y hora" obligatorio>
        <input type="datetime-local" required min={ahoraLocalISO()} value={fecha} onChange={(e) => setFecha(e.target.value)} />
      </Campo>
      <Campo etiqueta="Modalidad" obligatorio>
        <select value={modalidad} onChange={(e) => setModalidad(e.target.value as ModalidadEntrevista)}>
          {Object.entries(MODALIDADES).map(([valor, texto]) => (
            <option key={valor} value={valor}>
              {texto}
            </option>
          ))}
        </select>
      </Campo>
      <Campo etiqueta="Notas para el adoptante" ayuda="Dirección, link de la videollamada, qué traer…">
        <textarea rows={3} value={notas} onChange={(e) => setNotas(e.target.value)} />
      </Campo>
      <BotonesFormulario enviando={enviando} texto="Agendar" alCancelar={alCancelar} />
    </form>
  )
}

function FormResultado({ enviando, alEnviar, alCancelar }: PropsFormulario<{ resultado: ResultadoEntrevista; notas?: string }>) {
  const [resultado, setResultado] = useState<ResultadoEntrevista | ''>('')
  const [notas, setNotas] = useState('')
  const [falta, setFalta] = useState(false)

  function enviar(e: FormEvent) {
    e.preventDefault()
    if (!resultado) {
      setFalta(true)
      return
    }
    alEnviar({ resultado, notas: notas.trim() || undefined })
  }

  return (
    <form className="formulario" onSubmit={enviar}>
      <Grupo etiqueta="¿Cómo salió?" obligatorio error={falta ? 'Elegí un resultado' : undefined}>
        <Opciones<ResultadoEntrevista>
          nombre="resultado"
          valor={resultado}
          opciones={[
            { valor: 'FAVORABLE', texto: RESULTADOS.FAVORABLE },
            { valor: 'DESFAVORABLE', texto: RESULTADOS.DESFAVORABLE },
          ]}
          alCambiar={setResultado}
        />
      </Grupo>
      <Campo etiqueta="Notas">
        <textarea rows={3} value={notas} onChange={(e) => setNotas(e.target.value)} />
      </Campo>
      <BotonesFormulario enviando={enviando} texto="Guardar resultado" alCancelar={alCancelar} />
    </form>
  )
}

function FormRechazo({ enviando, alEnviar, alCancelar }: PropsFormulario<string>) {
  const [motivo, setMotivo] = useState('')
  return (
    <form
      className="formulario"
      onSubmit={(e) => {
        e.preventDefault()
        alEnviar(motivo.trim())
      }}
    >
      <Campo etiqueta="Motivo del rechazo" obligatorio ayuda="Lo va a ver el adoptante.">
        <textarea required maxLength={500} rows={3} value={motivo} onChange={(e) => setMotivo(e.target.value)} />
      </Campo>
      <BotonesFormulario enviando={enviando} texto="Rechazar" alCancelar={alCancelar} />
    </form>
  )
}

function FormEntrega({ enviando, alEnviar, alCancelar }: PropsFormulario<{ fechaEntrega: string; observaciones?: string }>) {
  const [fechaEntrega, setFechaEntrega] = useState(hoyISO())
  const [observaciones, setObservaciones] = useState('')
  return (
    <form
      className="formulario"
      onSubmit={(e) => {
        e.preventDefault()
        alEnviar({ fechaEntrega, observaciones: observaciones.trim() || undefined })
      }}
    >
      <Campo etiqueta="Fecha de entrega" obligatorio>
        <input type="date" required max={hoyISO()} value={fechaEntrega} onChange={(e) => setFechaEntrega(e.target.value)} />
      </Campo>
      <Campo etiqueta="Observaciones">
        <textarea rows={3} value={observaciones} onChange={(e) => setObservaciones(e.target.value)} />
      </Campo>
      <BotonesFormulario enviando={enviando} texto="Registrar entrega" alCancelar={alCancelar} />
    </form>
  )
}
