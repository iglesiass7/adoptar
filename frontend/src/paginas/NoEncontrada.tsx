import { Link } from 'react-router'
import { Vacio } from '../componentes/Estados'

export default function NoEncontrada() {
  return (
    <Vacio titulo="No encontramos esta página">
      <p className="detalle-suave">Puede que el enlace esté mal escrito o que la página ya no exista.</p>
      <Link to="/" className="boton">
        Ir al catálogo
      </Link>
    </Vacio>
  )
}
