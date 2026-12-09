// CU · Gestionar la cuenta: datos de contacto y contraseña (para cualquier rol).
import { useState, type FormEvent } from 'react'
import { Link } from 'react-router'
import { cuenta } from '../api/servicios'
import { ROLES } from '../api/tipos'
import { Aviso, MensajeError, TituloPagina } from '../componentes/Estados'
import { BotonEnviar, Campo } from '../componentes/Formulario'
import { useSesion } from '../sesion/sesion'
import { useEnvio } from '../util/useCarga'

export default function MiCuenta() {
  const { usuario } = useSesion()
  if (!usuario) return null

  return (
    <div className="mediano">
      <TituloPagina titulo="Mi cuenta" bajada={`${usuario.email} · ${ROLES[usuario.rol]}`}>
        {usuario.rol === 'REFUGIO' && (
          <Link to={`/refugios/${usuario.id}`} className="boton boton-secundario">
            Ver mi perfil público
          </Link>
        )}
        {usuario.rol === 'ADOPTANTE' && (
          <Link to="/perfil" className="boton boton-secundario">
            Mi perfil de adoptante
          </Link>
        )}
      </TituloPagina>
      <div className="pila">
        <DatosDeContacto />
        <CambioDePassword />
      </div>
    </div>
  )
}

function DatosDeContacto() {
  const { usuario, actualizarUsuario } = useSesion()
  const [nombre, setNombre] = useState(usuario?.nombre ?? '')
  const [telefono, setTelefono] = useState(usuario?.telefono ?? '')
  const [guardado, setGuardado] = useState(false)
  const { enviando, error, errores, enviar } = useEnvio()

  async function alEnviar(e: FormEvent) {
    e.preventDefault()
    setGuardado(false)
    await enviar(async () => {
      const actualizado = await cuenta.editar({ nombre: nombre.trim(), telefono: telefono.trim() || undefined })
      actualizarUsuario(actualizado)
      setGuardado(true)
    })
  }

  return (
    <section className="tarjeta">
      <h2>Datos de contacto</h2>
      <form className="formulario" onSubmit={alEnviar}>
        {guardado && <Aviso tipo="ok">Guardamos tus datos.</Aviso>}
        <MensajeError error={error} />
        <div className="fila-campos">
          <Campo etiqueta="Nombre" obligatorio error={errores.nombre}>
            <input required maxLength={120} value={nombre} onChange={(e) => setNombre(e.target.value)} />
          </Campo>
          <Campo etiqueta="Teléfono" error={errores.telefono}>
            <input type="tel" maxLength={30} value={telefono} onChange={(e) => setTelefono(e.target.value)} />
          </Campo>
        </div>
        <div className="acciones-formulario">
          <BotonEnviar enviando={enviando}>Guardar datos</BotonEnviar>
        </div>
      </form>
    </section>
  )
}

function CambioDePassword() {
  const [actual, setActual] = useState('')
  const [nueva, setNueva] = useState('')
  const [repetir, setRepetir] = useState('')
  const [noCoinciden, setNoCoinciden] = useState(false)
  const [cambiada, setCambiada] = useState(false)
  const { enviando, error, errores, enviar } = useEnvio()

  async function alEnviar(e: FormEvent) {
    e.preventDefault()
    setCambiada(false)
    if (nueva !== repetir) {
      setNoCoinciden(true)
      return
    }
    setNoCoinciden(false)
    const ok = await enviar(() => cuenta.cambiarPassword({ passwordActual: actual, passwordNueva: nueva }))
    if (ok) {
      setActual('')
      setNueva('')
      setRepetir('')
      setCambiada(true)
    }
  }

  return (
    <section className="tarjeta">
      <h2>Cambiar contraseña</h2>
      <form className="formulario" onSubmit={alEnviar}>
        {cambiada && <Aviso tipo="ok">Listo, la próxima vez ingresá con la contraseña nueva.</Aviso>}
        <MensajeError error={error} />
        <Campo etiqueta="Contraseña actual" obligatorio error={errores.passwordActual}>
          <input
            type="password"
            required
            autoComplete="current-password"
            value={actual}
            onChange={(e) => setActual(e.target.value)}
          />
        </Campo>
        <div className="fila-campos">
          <Campo etiqueta="Contraseña nueva" obligatorio error={errores.passwordNueva} ayuda="Mínimo 8 caracteres.">
            <input
              type="password"
              required
              minLength={8}
              maxLength={72}
              autoComplete="new-password"
              value={nueva}
              onChange={(e) => setNueva(e.target.value)}
            />
          </Campo>
          <Campo etiqueta="Repetí la contraseña nueva" obligatorio error={noCoinciden ? 'Las contraseñas no coinciden' : undefined}>
            <input
              type="password"
              required
              autoComplete="new-password"
              value={repetir}
              onChange={(e) => setRepetir(e.target.value)}
            />
          </Campo>
        </div>
        <div className="acciones-formulario">
          <BotonEnviar enviando={enviando}>Cambiar contraseña</BotonEnviar>
        </div>
      </form>
    </section>
  )
}
