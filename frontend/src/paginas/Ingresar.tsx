// CU · Iniciar sesión
import { useState, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { Aviso, MensajeError, Vacio } from '../componentes/Estados'
import { BotonEnviar, Campo } from '../componentes/Formulario'
import { inicioSegunRol, useSesion } from '../sesion/sesion'
import { rutaInterna } from '../util/parametros'
import { useEnvio } from '../util/useCarga'

// Las cuentas de los datos de prueba (db/demo). Están documentadas en el README.
const CLAVE_DEMO = 'adoptar123'
const CUENTAS_DEMO = [
  { texto: 'Adoptante', email: 'ana@adoptar.test' },
  { texto: 'Refugio', email: 'refugio.sur@adoptar.test' },
  { texto: 'Administración', email: 'admin@adoptar.test' },
]

export default function Ingresar() {
  const { usuario, ingresar } = useSesion()
  const navegar = useNavigate()
  const [parametros] = useSearchParams()
  // ?desde=/ruta → a dónde volver después de ingresar; ?vencida=1 → el token venció mientras se usaba la app
  const desde = rutaInterna(parametros.get('desde'))
  const vencida = parametros.has('vencida')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const { enviando, error, enviar } = useEnvio()

  async function entrar(emailUsado: string, passwordUsada: string) {
    await enviar(async () => {
      const usuarioIngresado = await ingresar(emailUsado.trim(), passwordUsada)
      navegar(desde ?? inicioSegunRol(usuarioIngresado.rol), { replace: true })
    })
  }

  function alEnviar(e: FormEvent) {
    e.preventDefault()
    void entrar(email, password)
  }

  // Mientras se envía, la sesión ya puede estar cargada: no mostrar este cartel en ese instante
  if (usuario && !enviando) {
    return (
      <div className="angosto">
        <Vacio titulo={`Ya iniciaste sesión como ${usuario.nombre}`}>
          <Link to={inicioSegunRol(usuario.rol)} className="boton">
            Ir al inicio
          </Link>
        </Vacio>
      </div>
    )
  }

  return (
    <div className="angosto">
      {vencida && <Aviso tipo="aviso" titulo="Tu sesión venció">Ingresá de nuevo para seguir.</Aviso>}
      {desde && !vencida && <Aviso tipo="info">Ingresá para continuar.</Aviso>}

      <section className="tarjeta tarjeta-acceso">
        <h1>Ingresar</h1>
        <p className="bajada">Con el email y la contraseña de tu cuenta.</p>

        <form className="formulario" onSubmit={alEnviar} style={{ marginTop: 20 }}>
          <MensajeError error={error} />
          <Campo etiqueta="Email">
            <input
              type="email"
              autoComplete="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </Campo>
          <Campo etiqueta="Contraseña">
            <input
              type="password"
              autoComplete="current-password"
              required
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </Campo>
          <BotonEnviar enviando={enviando} textoEnviando="Ingresando…">
            Ingresar
          </BotonEnviar>
        </form>

        <div className="demo">
          <p className="detalle-suave">
            ¿Probando la demo? Entrá con una cuenta de prueba (contraseña <code>{CLAVE_DEMO}</code>):
          </p>
          <div className="demo-botones">
            {CUENTAS_DEMO.map((cuenta) => (
              <button
                key={cuenta.email}
                type="button"
                className="boton boton-secundario boton-chico"
                disabled={enviando}
                onClick={() => {
                  setEmail(cuenta.email)
                  setPassword(CLAVE_DEMO)
                  void entrar(cuenta.email, CLAVE_DEMO)
                }}
              >
                {cuenta.texto}
              </button>
            ))}
          </div>
        </div>
      </section>

      <p className="al-pie">
        ¿No tenés cuenta? <Link to="/registro">Creá una</Link>
      </p>
    </div>
  )
}
