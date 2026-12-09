// Panel del refugio: estado de la verificación, números rápidos y sus mascotas publicadas.
import { useState } from 'react'
import { Link, useLocation } from 'react-router'
import { cuestionario, mascotas, refugios, solicitudes } from '../../api/servicios'
import type { MascotaResumen } from '../../api/tipos'
import { Aviso, Cargando, MensajeError, TituloPagina, Vacio } from '../../componentes/Estados'
import { BotonConfirmar } from '../../componentes/Formulario'
import { IconoMas } from '../../componentes/Iconos'
import { InsigniaVerificacion } from '../../componentes/Insignias'
import { Paginacion } from '../../componentes/Paginacion'
import { TarjetaMascota } from '../../componentes/TarjetaMascota'
import { useSesion } from '../../sesion/sesion'
import { useCarga, useEnvio } from '../../util/useCarga'

export default function Panel() {
  const { usuario } = useSesion()
  const refugioId = usuario?.id ?? 0
  const estado = useLocation().state as { aviso?: string; bienvenida?: boolean } | null
  const [pagina, setPagina] = useState(0)

  const perfil = useCarga(() => refugios.miPerfil(), [])
  const propias = useCarga(
    () => mascotas.buscar({ refugioId, soloDisponibles: false, pagina, porPagina: 12 }),
    [refugioId, pagina],
  )
  // Para los números de arriba alcanza con el total de cada consulta (se pide de a 1 elemento)
  const cifras = useCarga(async () => {
    const [nuevas, recibidas, disponibles, preguntas] = await Promise.all([
      solicitudes.recibidas({ estado: 'ENVIADA', porPagina: 1 }),
      solicitudes.recibidas({ porPagina: 1 }),
      mascotas.buscar({ refugioId, porPagina: 1 }),
      cuestionario.mias(),
    ])
    return {
      nuevas: nuevas.totalElementos,
      recibidas: recibidas.totalElementos,
      disponibles: disponibles.totalElementos,
      preguntas: preguntas.filter((p) => p.activa).length,
    }
  }, [refugioId])
  const baja = useEnvio()

  if (perfil.error) return <MensajeError error={perfil.error} reintentar={perfil.recargar} />
  if (!perfil.datos) return <Cargando />

  const refugio = perfil.datos
  const verificado = refugio.estadoVerificacion === 'VERIFICADO'
  // Mientras se actualizan los números, se siguen mostrando los anteriores
  const numeros = cifras.datos ?? cifras.anteriores

  const darDeBaja = (mascota: MascotaResumen) =>
    baja.enviar(async () => {
      await mascotas.darDeBaja(mascota.id)
      propias.cambiarDatos((p) => ({
        ...p,
        contenido: p.contenido.map((m) => (m.id === mascota.id ? { ...m, estado: 'NO_DISPONIBLE' } : m)),
      }))
      // Al darla de baja se cancelan sus solicitudes activas: los números cambian
      cifras.recargar()
    })

  return (
    <>
      {estado?.aviso && <Aviso tipo="ok">{estado.aviso}</Aviso>}
      {estado?.bienvenida && (
        <Aviso tipo="ok" titulo="¡Te damos la bienvenida a AdoptAR!">
          Ya creamos la cuenta de tu refugio.
        </Aviso>
      )}

      <TituloPagina
        titulo={refugio.razonSocial}
        bajada={
          <>
            Panel del refugio · <InsigniaVerificacion estado={refugio.estadoVerificacion} />
          </>
        }
      >
        <Link to={`/refugios/${refugioId}`} className="boton boton-secundario">
          Ver perfil público
        </Link>
        {verificado && (
          <Link to="/panel/mascotas/nueva" className="boton">
            <IconoMas tamanio={18} />
            Publicar mascota
          </Link>
        )}
      </TituloPagina>

      {refugio.estadoVerificacion === 'PENDIENTE' && (
        <Aviso tipo="aviso" titulo="Tu refugio está pendiente de verificación">
          <p>
            La administración tiene que revisar tus datos. Hasta entonces no podés publicar mascotas, pero ya podés
            armar el <Link to="/panel/cuestionario">cuestionario de adopción</Link>.
          </p>
        </Aviso>
      )}
      {refugio.estadoVerificacion === 'RECHAZADO' && (
        <Aviso tipo="error" titulo="La verificación de tu refugio fue rechazada">
          <p>Revisá tus datos y comunicate con la administración de AdoptAR.</p>
        </Aviso>
      )}

      <div className="cifras">
        <Link to="/panel/solicitudes?estado=ENVIADA" className="cifra">
          <span className="cifra-numero">{numeros?.nuevas ?? '–'}</span>
          <span className="cifra-texto">Solicitudes nuevas</span>
        </Link>
        <Link to="/panel/solicitudes" className="cifra">
          <span className="cifra-numero">{numeros?.recibidas ?? '–'}</span>
          <span className="cifra-texto">Solicitudes recibidas</span>
        </Link>
        <div className="cifra">
          <span className="cifra-numero">{numeros?.disponibles ?? '–'}</span>
          <span className="cifra-texto">Mascotas disponibles</span>
        </div>
        <Link to="/panel/cuestionario" className="cifra">
          <span className="cifra-numero">{numeros?.preguntas ?? '–'}</span>
          <span className="cifra-texto">Preguntas en el cuestionario</span>
        </Link>
      </div>

      <div className="seccion-titulo">
        <h2>Tus mascotas</h2>
        {propias.datos && <span className="detalle-suave">{propias.datos.totalElementos} en total</span>}
      </div>
      <MensajeError error={baja.error} />
      {propias.error ? (
        <MensajeError error={propias.error} reintentar={propias.recargar} />
      ) : !propias.datos ? (
        <Cargando />
      ) : propias.datos.contenido.length === 0 ? (
        <Vacio titulo="Todavía no publicaste mascotas">
          {verificado ? (
            <Link to="/panel/mascotas/nueva" className="boton">
              Publicar la primera
            </Link>
          ) : (
            <p className="detalle-suave">Vas a poder publicar cuando la administración verifique tu refugio.</p>
          )}
        </Vacio>
      ) : (
        <>
          <div className="grilla-mascotas">
            {propias.datos.contenido.map((mascota) => (
              <TarjetaMascota
                key={mascota.id}
                mascota={mascota}
                mostrarEstado
                acciones={
                  <>
                    <Link to={`/panel/mascotas/${mascota.id}/editar`} className="boton boton-secundario boton-chico">
                      Editar
                    </Link>
                    {(mascota.estado === 'DISPONIBLE' || mascota.estado === 'RESERVADA') && (
                      <BotonConfirmar
                        texto="Dar de baja"
                        pregunta="Se cancelan sus solicitudes activas. ¿Seguro?"
                        confirmar="Sí, dar de baja"
                        peligro
                        chico
                        deshabilitado={baja.enviando}
                        alConfirmar={() => darDeBaja(mascota)}
                      />
                    )}
                  </>
                }
              />
            ))}
          </div>
          <Paginacion pagina={propias.datos.pagina} totalPaginas={propias.datos.totalPaginas} alCambiar={setPagina} />
        </>
      )}
    </>
  )
}
