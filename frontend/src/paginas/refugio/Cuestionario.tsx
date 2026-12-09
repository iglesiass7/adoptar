// CU · Configurar el cuestionario de adopción del refugio: alta, edición y baja de preguntas.
// Las preguntas no se borran: se desactivan, así las solicitudes viejas conservan sus respuestas.
import { useState, type FormEvent } from 'react'
import { cuestionario, type DatosPregunta } from '../../api/servicios'
import { TIPOS_PREGUNTA, type Pregunta, type TipoPregunta } from '../../api/tipos'
import { Cargando, MensajeError, TituloPagina, Vacio, Volver } from '../../componentes/Estados'
import { BotonConfirmar, BotonEnviar, Campo, Casilla } from '../../componentes/Formulario'
import { IconoMas } from '../../componentes/Iconos'
import { Insignia } from '../../componentes/Insignias'
import { useCarga, useEnvio } from '../../util/useCarga'

export default function Cuestionario() {
  const carga = useCarga(() => cuestionario.mias(), [])
  const [editando, setEditando] = useState<number | 'nueva' | null>(null)
  const [verDesactivadas, setVerDesactivadas] = useState(false)
  const { enviando, error, errores, enviar } = useEnvio()

  if (carga.error) return <MensajeError error={carga.error} reintentar={carga.recargar} />
  if (!carga.datos) return <Cargando />

  const preguntas = [...carga.datos].sort((a, b) => a.orden - b.orden || a.id - b.id)
  const desactivadas = preguntas.filter((p) => !p.activa).length
  const visibles = verDesactivadas ? preguntas : preguntas.filter((p) => p.activa)
  const siguienteOrden = Math.max(0, ...preguntas.map((p) => p.orden)) + 1

  const guardar = (datos: DatosPregunta, id?: number) =>
    enviar(async () => {
      const guardada = id ? await cuestionario.editar(id, datos) : await cuestionario.crear(datos)
      carga.cambiarDatos((lista) => (id ? lista.map((p) => (p.id === id ? guardada : p)) : [...lista, guardada]))
      setEditando(null)
    })

  const desactivar = (pregunta: Pregunta) =>
    enviar(async () => {
      await cuestionario.desactivar(pregunta.id)
      carga.cambiarDatos((lista) => lista.map((p) => (p.id === pregunta.id ? { ...p, activa: false } : p)))
    })

  return (
    <div className="mediano">
      <Volver a="/panel" texto="Volver al panel" />
      <TituloPagina
        titulo="Cuestionario de adopción"
        bajada="Cada adoptante lo responde al enviar una solicitud para cualquiera de tus mascotas."
      >
        {editando !== 'nueva' && (
          <button type="button" className="boton" onClick={() => setEditando('nueva')}>
            <IconoMas tamanio={18} />
            Agregar pregunta
          </button>
        )}
      </TituloPagina>

      <MensajeError error={error} />

      {editando === 'nueva' && (
        <section className="tarjeta" style={{ marginBottom: 16 }}>
          <h2>Nueva pregunta</h2>
          <FormPregunta
            inicial={{ texto: '', tipo: 'TEXTO', obligatoria: true, orden: siguienteOrden }}
            enviando={enviando}
            errores={errores}
            textoBoton="Agregar"
            alGuardar={(datos) => guardar(datos)}
            alCancelar={() => setEditando(null)}
          />
        </section>
      )}

      {visibles.length === 0 ? (
        <Vacio titulo="Todavía no hay preguntas">
          <p className="detalle-suave">
            Sin preguntas, los adoptantes envían la solicitud directamente. Sumá las que te ayuden a conocerlos.
          </p>
        </Vacio>
      ) : (
        <ul className="lista">
          {visibles.map((pregunta) => (
            <li key={pregunta.id} className={pregunta.activa ? '' : 'fila-inactiva'}>
              {editando === pregunta.id ? (
                <div className="fila">
                  <div style={{ width: '100%' }}>
                    <FormPregunta
                      inicial={pregunta}
                      enviando={enviando}
                      errores={errores}
                      textoBoton="Guardar"
                      alGuardar={(datos) => guardar(datos, pregunta.id)}
                      alCancelar={() => setEditando(null)}
                    />
                  </div>
                </div>
              ) : (
                <div className="fila">
                  <span className="pregunta-orden" title="Orden">
                    {pregunta.orden}
                  </span>
                  <div className="fila-principal">
                    <span className="fila-titulo">{pregunta.texto}</span>
                    <div className="etiquetas">
                      <Insignia color="info" texto={TIPOS_PREGUNTA[pregunta.tipo]} />
                      <Insignia
                        color={pregunta.obligatoria ? 'acento' : 'neutro'}
                        texto={pregunta.obligatoria ? 'Obligatoria' : 'Opcional'}
                      />
                      {!pregunta.activa && <Insignia color="neutro" texto="Desactivada" />}
                    </div>
                  </div>
                  {pregunta.activa && (
                    <div className="etiquetas">
                      <button
                        type="button"
                        className="boton boton-texto boton-chico"
                        onClick={() => setEditando(pregunta.id)}
                      >
                        Editar
                      </button>
                      <BotonConfirmar
                        texto="Desactivar"
                        pregunta="¿Desactivar?"
                        confirmar="Sí"
                        peligro
                        chico
                        deshabilitado={enviando}
                        alConfirmar={() => desactivar(pregunta)}
                      />
                    </div>
                  )}
                </div>
              )}
            </li>
          ))}
        </ul>
      )}

      {desactivadas > 0 && (
        <p className="al-pie">
          <Casilla
            etiqueta={`Mostrar las desactivadas (${desactivadas})`}
            marcada={verDesactivadas}
            alCambiar={setVerDesactivadas}
          />
        </p>
      )}
    </div>
  )
}

function FormPregunta({
  inicial,
  enviando,
  errores,
  textoBoton,
  alGuardar,
  alCancelar,
}: {
  inicial: DatosPregunta
  enviando: boolean
  errores: Record<string, string>
  textoBoton: string
  alGuardar: (datos: DatosPregunta) => void
  alCancelar: () => void
}) {
  const [texto, setTexto] = useState(inicial.texto)
  const [tipo, setTipo] = useState<TipoPregunta>(inicial.tipo)
  const [obligatoria, setObligatoria] = useState(inicial.obligatoria)
  const [orden, setOrden] = useState(String(inicial.orden))

  function enviar(e: FormEvent) {
    e.preventDefault()
    alGuardar({ texto: texto.trim(), tipo, obligatoria, orden: Number(orden) })
  }

  return (
    <form className="formulario" onSubmit={enviar}>
      <Campo etiqueta="Pregunta" obligatorio error={errores.texto}>
        <input required maxLength={300} value={texto} onChange={(e) => setTexto(e.target.value)} />
      </Campo>
      <div className="fila-campos">
        <Campo etiqueta="Tipo de respuesta" error={errores.tipo}>
          <select value={tipo} onChange={(e) => setTipo(e.target.value as TipoPregunta)}>
            {Object.entries(TIPOS_PREGUNTA).map(([valor, nombre]) => (
              <option key={valor} value={valor}>
                {nombre}
              </option>
            ))}
          </select>
        </Campo>
        <Campo etiqueta="Orden" error={errores.orden} ayuda="Las preguntas se muestran de menor a mayor.">
          <input type="number" required min={1} max={999} value={orden} onChange={(e) => setOrden(e.target.value)} />
        </Campo>
      </div>
      <Casilla etiqueta="Es obligatoria" marcada={obligatoria} alCambiar={setObligatoria} />
      <div className="acciones-formulario">
        <BotonEnviar enviando={enviando}>{textoBoton}</BotonEnviar>
        <button type="button" className="boton boton-texto" onClick={alCancelar}>
          Cancelar
        </button>
      </div>
    </form>
  )
}
