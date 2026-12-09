// CU · Verificar refugios (administración): aprobar o rechazar los que se registraron.
import { useState } from 'react'
import { refugios } from '../../api/servicios'
import type { Refugio } from '../../api/tipos'
import { Aviso, Cargando, MensajeError, TituloPagina, Vacio } from '../../componentes/Estados'
import { BotonConfirmar } from '../../componentes/Formulario'
import { IconoUbicacion } from '../../componentes/Iconos'
import { InsigniaVerificacion } from '../../componentes/Insignias'
import { useCarga, useEnvio } from '../../util/useCarga'

export default function AdminRefugios() {
  const carga = useCarga(() => refugios.pendientes(), [])
  const [resuelto, setResuelto] = useState<string | null>(null)
  const { enviando, error, enviar } = useEnvio()

  const resolver = (refugio: Refugio, verificar: boolean) =>
    enviar(async () => {
      const actualizado = verificar
        ? await refugios.verificar(refugio.usuarioId)
        : await refugios.rechazar(refugio.usuarioId)
      carga.cambiarDatos((lista) => lista.filter((r) => r.usuarioId !== refugio.usuarioId))
      setResuelto(
        actualizado.estadoVerificacion === 'VERIFICADO'
          ? `Verificaste a ${actualizado.razonSocial}: ya puede publicar mascotas.`
          : `Rechazaste a ${actualizado.razonSocial}.`,
      )
    })

  return (
    <>
      <TituloPagina
        titulo="Verificación de refugios"
        bajada="Revisá los datos de cada refugio antes de habilitarlo para publicar mascotas."
      />
      {resuelto && <Aviso tipo="ok">{resuelto}</Aviso>}
      <MensajeError error={error} />

      {carga.error ? (
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      ) : !carga.datos ? (
        <Cargando />
      ) : carga.datos.length === 0 ? (
        <Vacio titulo="No hay refugios pendientes de verificación">
          <p className="detalle-suave">Cuando se registre uno nuevo, va a aparecer acá.</p>
        </Vacio>
      ) : (
        <div className="grilla-tarjetas">
          {carga.datos.map((refugio) => (
            <article key={refugio.usuarioId} className="tarjeta tarjeta-refugio">
              <div className="entre">
                <h2 style={{ margin: 0 }}>{refugio.razonSocial}</h2>
                <InsigniaVerificacion estado={refugio.estadoVerificacion} />
              </div>
              <dl className="datos-lista">
                <dt>CUIT</dt>
                <dd>{refugio.cuit}</dd>
                <dt>Ubicación</dt>
                <dd className="lugar">
                  <IconoUbicacion tamanio={15} />
                  {refugio.localidad}, {refugio.provincia}
                </dd>
                {refugio.direccion && (
                  <>
                    <dt>Dirección</dt>
                    <dd>{refugio.direccion}</dd>
                  </>
                )}
              </dl>
              {refugio.descripcion && <p className="detalle-suave texto-largo">{refugio.descripcion}</p>}
              <div className="acciones-formulario">
                <button
                  type="button"
                  className="boton"
                  disabled={enviando}
                  onClick={() => resolver(refugio, true)}
                >
                  Verificar
                </button>
                <BotonConfirmar
                  texto="Rechazar"
                  pregunta="¿Rechazar este refugio?"
                  confirmar="Sí, rechazar"
                  peligro
                  deshabilitado={enviando}
                  alConfirmar={() => resolver(refugio, false)}
                />
              </div>
            </article>
          ))}
        </div>
      )}
    </>
  )
}
