// CU · Registrarse como adoptante o como refugio. Al terminar, la sesión queda iniciada.
import { useState, type ChangeEvent, type FormEvent } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { auth } from '../api/servicios'
import { PROVINCIAS } from '../api/tipos'
import { MensajeError, Vacio } from '../componentes/Estados'
import { BotonEnviar, Campo, Opciones } from '../componentes/Formulario'
import { inicioSegunRol, useSesion } from '../sesion/sesion'
import { useEnvio } from '../util/useCarga'

type TipoCuenta = 'adoptante' | 'refugio'

const VACIO = {
  nombre: '',
  email: '',
  telefono: '',
  password: '',
  repetir: '',
  razonSocial: '',
  cuit: '',
  provincia: '',
  localidad: '',
  direccion: '',
  descripcion: '',
}
type Datos = typeof VACIO

/** Deja solo los números y agrega los guiones del CUIT a medida que se escribe: 30712345671 → 30-71234567-1 */
function formatearCuit(valor: string): string {
  const numeros = valor.replace(/\D/g, '').slice(0, 11)
  if (numeros.length <= 2) return numeros
  if (numeros.length <= 10) return `${numeros.slice(0, 2)}-${numeros.slice(2)}`
  return `${numeros.slice(0, 2)}-${numeros.slice(2, 10)}-${numeros.slice(10)}`
}

/** Los campos opcionales vacíos no se mandan */
const opcional = (texto: string) => texto.trim() || undefined

export default function Registro() {
  const [parametros, setParametros] = useSearchParams()
  const tipo: TipoCuenta = parametros.get('tipo') === 'refugio' ? 'refugio' : 'adoptante'
  const { usuario, ingresar } = useSesion()
  const navegar = useNavigate()
  const [datos, setDatos] = useState<Datos>(VACIO)
  const [noCoinciden, setNoCoinciden] = useState(false)
  const { enviando, error, errores, enviar } = useEnvio()

  const cambiar =
    (campo: keyof Datos) => (e: ChangeEvent<HTMLInputElement | HTMLSelectElement | HTMLTextAreaElement>) =>
      setDatos((actuales) => ({ ...actuales, [campo]: e.target.value }))

  async function alEnviar(e: FormEvent) {
    e.preventDefault()
    if (datos.password !== datos.repetir) {
      setNoCoinciden(true)
      return
    }
    setNoCoinciden(false)
    await enviar(async () => {
      const comunes = {
        email: datos.email.trim(),
        password: datos.password,
        nombre: datos.nombre.trim(),
        telefono: opcional(datos.telefono),
      }
      if (tipo === 'refugio') {
        await auth.registrarRefugio({
          ...comunes,
          razonSocial: datos.razonSocial.trim(),
          cuit: datos.cuit,
          provincia: datos.provincia,
          localidad: datos.localidad.trim(),
          direccion: opcional(datos.direccion),
          descripcion: opcional(datos.descripcion),
        })
      } else {
        await auth.registrarAdoptante(comunes)
      }
      const nuevo = await ingresar(comunes.email, comunes.password)
      navegar(nuevo.rol === 'ADOPTANTE' ? '/perfil' : inicioSegunRol(nuevo.rol), {
        replace: true,
        state: { bienvenida: true },
      })
    })
  }

  if (usuario && !enviando) {
    return (
      <div className="angosto">
        <Vacio titulo={`Ya tenés una cuenta y estás adentro, ${usuario.nombre}`}>
          <Link to={inicioSegunRol(usuario.rol)} className="boton">
            Ir al inicio
          </Link>
        </Vacio>
      </div>
    )
  }

  return (
    <div className="mediano">
      <section className="tarjeta tarjeta-acceso">
        <h1>Crear cuenta</h1>
        <p className="bajada">Elegí cómo vas a usar AdoptAR.</p>

        <div style={{ margin: '18px 0 22px' }}>
          <Opciones<TipoCuenta>
            nombre="tipo"
            valor={tipo}
            opciones={[
              { valor: 'adoptante', texto: 'Quiero adoptar' },
              { valor: 'refugio', texto: 'Soy un refugio' },
            ]}
            alCambiar={(nuevo) => setParametros(nuevo === 'refugio' ? { tipo: 'refugio' } : {}, { replace: true })}
          />
        </div>

        <form className="formulario" onSubmit={alEnviar}>
          <MensajeError error={error} />

          {tipo === 'refugio' && (
            <>
              <h2>Datos del refugio</h2>
              <div className="fila-campos">
                <Campo etiqueta="Razón social" obligatorio error={errores.razonSocial}>
                  <input required maxLength={150} value={datos.razonSocial} onChange={cambiar('razonSocial')} />
                </Campo>
                <Campo etiqueta="CUIT" obligatorio error={errores.cuit} ayuda="Con o sin guiones: 30-12345678-9">
                  <input
                    required
                    inputMode="numeric"
                    value={datos.cuit}
                    onChange={(e) => setDatos((d) => ({ ...d, cuit: formatearCuit(e.target.value) }))}
                  />
                </Campo>
              </div>
              <div className="fila-campos">
                <Campo etiqueta="Provincia" obligatorio error={errores.provincia}>
                  <select required value={datos.provincia} onChange={cambiar('provincia')}>
                    <option value="">Elegí una</option>
                    {PROVINCIAS.map((nombre) => (
                      <option key={nombre}>{nombre}</option>
                    ))}
                  </select>
                </Campo>
                <Campo etiqueta="Localidad" obligatorio error={errores.localidad}>
                  <input required maxLength={80} value={datos.localidad} onChange={cambiar('localidad')} />
                </Campo>
              </div>
              <Campo etiqueta="Dirección" error={errores.direccion} ayuda="Opcional. Se muestra en tu perfil público.">
                <input maxLength={200} value={datos.direccion} onChange={cambiar('direccion')} />
              </Campo>
              <Campo etiqueta="Descripción" error={errores.descripcion} ayuda="Opcional. Contá quiénes son y cómo trabajan.">
                <textarea rows={3} value={datos.descripcion} onChange={cambiar('descripcion')} />
              </Campo>
              <h2>Persona responsable</h2>
            </>
          )}

          <div className="fila-campos">
            <Campo etiqueta={tipo === 'refugio' ? 'Nombre y apellido' : 'Tu nombre y apellido'} obligatorio error={errores.nombre}>
              <input required maxLength={120} autoComplete="name" value={datos.nombre} onChange={cambiar('nombre')} />
            </Campo>
            <Campo etiqueta="Teléfono" error={errores.telefono} ayuda="Opcional. Para coordinar la adopción.">
              <input type="tel" maxLength={30} autoComplete="tel" value={datos.telefono} onChange={cambiar('telefono')} />
            </Campo>
          </div>
          <Campo etiqueta="Email" obligatorio error={errores.email}>
            <input type="email" required autoComplete="email" value={datos.email} onChange={cambiar('email')} />
          </Campo>
          <div className="fila-campos">
            <Campo etiqueta="Contraseña" obligatorio error={errores.password} ayuda="Mínimo 8 caracteres.">
              <input
                type="password"
                required
                minLength={8}
                maxLength={72}
                autoComplete="new-password"
                value={datos.password}
                onChange={cambiar('password')}
              />
            </Campo>
            <Campo etiqueta="Repetí la contraseña" obligatorio error={noCoinciden ? 'Las contraseñas no coinciden' : undefined}>
              <input
                type="password"
                required
                autoComplete="new-password"
                value={datos.repetir}
                onChange={cambiar('repetir')}
              />
            </Campo>
          </div>

          {tipo === 'refugio' && (
            <p className="detalle-suave">
              Antes de publicar mascotas, la administración tiene que verificar los datos del refugio.
            </p>
          )}
          <div className="acciones-formulario">
            <BotonEnviar enviando={enviando} textoEnviando="Creando cuenta…">
              Crear cuenta
            </BotonEnviar>
          </div>
        </form>
      </section>
      <p className="al-pie">
        ¿Ya tenés cuenta? <Link to="/ingresar">Ingresá</Link>
      </p>
    </div>
  )
}
