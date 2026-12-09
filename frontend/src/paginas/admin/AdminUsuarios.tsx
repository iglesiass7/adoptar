// CU · Administrar usuarios: listado por rol y desactivación/reactivación de cuentas.
import { useSearchParams } from 'react-router'
import { usuarios } from '../../api/servicios'
import { ROLES, type Rol, type Usuario } from '../../api/tipos'
import { Cargando, MensajeError, TituloPagina, Vacio } from '../../componentes/Estados'
import { BotonConfirmar, Campo } from '../../componentes/Formulario'
import { Insignia } from '../../componentes/Insignias'
import { Paginacion } from '../../componentes/Paginacion'
import { useSesion } from '../../sesion/sesion'
import { conParametro, numeroDePagina, opcion } from '../../util/parametros'
import { useCarga, useEnvio } from '../../util/useCarga'

export default function AdminUsuarios() {
  const { usuario: yo } = useSesion()
  const [parametros, setParametros] = useSearchParams()
  const rol = opcion<Rol>(parametros.get('rol'), ROLES)
  const pagina = numeroDePagina(parametros)
  const carga = useCarga(() => usuarios.listar({ rol, pagina, tamanio: 20 }), [rol, pagina])
  const { enviando, error, enviar } = useEnvio()

  const cambiar = (clave: string, valor: string) =>
    setParametros((actuales) => conParametro(actuales, clave, valor), { replace: clave !== 'pagina' })

  const cambiarActivo = (usuario: Usuario) =>
    enviar(async () => {
      const actualizado = usuario.activo ? await usuarios.desactivar(usuario.id) : await usuarios.reactivar(usuario.id)
      carga.cambiarDatos((p) => ({ ...p, contenido: p.contenido.map((u) => (u.id === actualizado.id ? actualizado : u)) }))
    })

  return (
    <>
      <TituloPagina titulo="Usuarios" bajada="Una cuenta desactivada no puede iniciar sesión." />

      <div className="filtros-linea">
        <Campo etiqueta="Rol">
          <select value={rol ?? ''} onChange={(e) => cambiar('rol', e.target.value)}>
            <option value="">Todos</option>
            {Object.entries(ROLES).map(([valor, texto]) => (
              <option key={valor} value={valor}>
                {texto}
              </option>
            ))}
          </select>
        </Campo>
      </div>
      <MensajeError error={error} />

      {carga.error ? (
        <MensajeError error={carga.error} reintentar={carga.recargar} />
      ) : !carga.datos ? (
        <Cargando />
      ) : carga.datos.contenido.length === 0 ? (
        <Vacio titulo="No hay usuarios con ese rol" />
      ) : (
        <>
          <ul className="lista">
            {carga.datos.contenido.map((usuario) => (
              <li key={usuario.id} className={`fila ${usuario.activo ? '' : 'fila-inactiva'}`}>
                <div className="fila-principal">
                  <span className="fila-titulo">{usuario.nombre}</span>
                  <span className="detalle-suave">{usuario.email}</span>
                </div>
                <div className="etiquetas">
                  <Insignia color="info" texto={ROLES[usuario.rol]} />
                  {!usuario.activo && <Insignia color="neutro" texto="Desactivada" />}
                </div>
                {usuario.id !== yo?.id &&
                  (usuario.activo ? (
                    <BotonConfirmar
                      texto="Desactivar"
                      pregunta="¿Desactivar la cuenta?"
                      confirmar="Sí"
                      peligro
                      chico
                      deshabilitado={enviando}
                      alConfirmar={() => cambiarActivo(usuario)}
                    />
                  ) : (
                    <button
                      type="button"
                      className="boton boton-secundario boton-chico"
                      disabled={enviando}
                      onClick={() => cambiarActivo(usuario)}
                    >
                      Reactivar
                    </button>
                  ))}
              </li>
            ))}
          </ul>
          <Paginacion
            pagina={carga.datos.pagina}
            totalPaginas={carga.datos.totalPaginas}
            alCambiar={(nueva) => cambiar('pagina', nueva > 0 ? String(nueva) : '')}
          />
        </>
      )}
    </>
  )
}
