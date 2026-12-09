// Estado del sistema: consulta /actuator/health para ver si la API y la base responden.
// Era la pantalla de la iteración 0; queda como página de diagnóstico enlazada desde el pie.
import { useState } from 'react'
import { API_URL } from '../api/cliente'
import { obtenerSalud, type EstadoComponente } from '../api/salud'
import { TituloPagina } from '../componentes/Estados'
import { useCarga } from '../util/useCarga'

// En desarrollo Swagger se abre directo en el backend; en producción, en la URL pública.
const SWAGGER_URL = `${API_URL || 'http://localhost:8080'}/swagger-ui.html`

const ETIQUETAS: Record<EstadoComponente, string> = {
  UP: 'Funcionando',
  DOWN: 'Sin respuesta',
  OUT_OF_SERVICE: 'Fuera de servicio',
  UNKNOWN: 'Desconocido',
}

export default function Estado() {
  const [intento, setIntento] = useState(0)
  const carga = useCarga(() => obtenerSalud(), [intento])

  return (
    <div className="mediano">
      <TituloPagina titulo="Estado del sistema" bajada="Para revisar rápido si el backend y la base de datos están respondiendo." />
      <section className="tarjeta" aria-live="polite">
        {carga.cargando ? (
          <p className="detalle-suave">Consultando la API…</p>
        ) : carga.error ? (
          <ul className="estados">
            <Fila nombre="API" estado="DOWN" detalle={carga.error.message} />
          </ul>
        ) : (
          <ul className="estados">
            <Fila nombre="API" estado="UP" />
            <Fila nombre="Base de datos" estado={carga.datos?.components?.db?.status ?? 'UNKNOWN'} />
          </ul>
        )}
        <div className="acciones-formulario" style={{ marginTop: 20 }}>
          <button
            type="button"
            className="boton boton-secundario"
            onClick={() => setIntento((n) => n + 1)}
            disabled={carga.cargando}
          >
            Volver a verificar
          </button>
          <a href={SWAGGER_URL} target="_blank" rel="noreferrer">
            Documentación de la API (Swagger)
          </a>
        </div>
      </section>
    </div>
  )
}

function Fila(props: { nombre: string; estado: EstadoComponente; detalle?: string }) {
  return (
    <li className="estado">
      <span className={`punto punto-${props.estado.toLowerCase()}`} aria-hidden="true" />
      <span className="nombre">{props.nombre}</span>
      <span className="valor">{ETIQUETAS[props.estado]}</span>
      {props.detalle && <span className="detalle">{props.detalle}</span>}
    </li>
  )
}
