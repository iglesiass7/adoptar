// Mapa de pantallas de la app. Todas comparten el encabezado y el pie de <Diseno>.
// <Protegida> pide sesión (y el rol que corresponda) antes de mostrar la pantalla.
import { Route, Routes } from 'react-router'
import { Diseno } from './componentes/Diseno'
import { Protegida } from './componentes/Protegida'
import AdminRefugios from './paginas/admin/AdminRefugios'
import AdminUsuarios from './paginas/admin/AdminUsuarios'
import Catalogo from './paginas/Catalogo'
import DetalleSolicitud from './paginas/DetalleSolicitud'
import Estado from './paginas/Estado'
import FichaMascota from './paginas/FichaMascota'
import Ingresar from './paginas/Ingresar'
import MiCuenta from './paginas/MiCuenta'
import MiPerfil from './paginas/adoptante/MiPerfil'
import MisSolicitudes from './paginas/adoptante/MisSolicitudes'
import Solicitar from './paginas/adoptante/Solicitar'
import NoEncontrada from './paginas/NoEncontrada'
import Notificaciones from './paginas/Notificaciones'
import PerfilRefugio from './paginas/PerfilRefugio'
import Registro from './paginas/Registro'
import Cuestionario from './paginas/refugio/Cuestionario'
import { EditarMascota, NuevaMascota } from './paginas/refugio/FormMascota'
import Panel from './paginas/refugio/Panel'
import SolicitudesRecibidas from './paginas/refugio/SolicitudesRecibidas'

export default function App() {
  return (
    <Routes>
      <Route element={<Diseno />}>
        {/* Públicas */}
        <Route index element={<Catalogo />} />
        <Route path="mascotas/:id" element={<FichaMascota />} />
        <Route path="refugios/:id" element={<PerfilRefugio />} />
        <Route path="ingresar" element={<Ingresar />} />
        <Route path="registro" element={<Registro />} />
        <Route path="estado" element={<Estado />} />

        {/* Adoptante */}
        <Route path="mascotas/:id/solicitar" element={<Protegida roles={['ADOPTANTE']}><Solicitar /></Protegida>} />
        <Route path="perfil" element={<Protegida roles={['ADOPTANTE']}><MiPerfil /></Protegida>} />
        <Route path="mis-solicitudes" element={<Protegida roles={['ADOPTANTE']}><MisSolicitudes /></Protegida>} />

        {/* Refugio */}
        <Route path="panel" element={<Protegida roles={['REFUGIO']}><Panel /></Protegida>} />
        <Route path="panel/mascotas/nueva" element={<Protegida roles={['REFUGIO']}><NuevaMascota /></Protegida>} />
        <Route path="panel/mascotas/:id/editar" element={<Protegida roles={['REFUGIO']}><EditarMascota /></Protegida>} />
        <Route path="panel/cuestionario" element={<Protegida roles={['REFUGIO']}><Cuestionario /></Protegida>} />
        <Route path="panel/solicitudes" element={<Protegida roles={['REFUGIO']}><SolicitudesRecibidas /></Protegida>} />

        {/* Administración */}
        <Route path="admin/refugios" element={<Protegida roles={['ADMIN']}><AdminRefugios /></Protegida>} />
        <Route path="admin/usuarios" element={<Protegida roles={['ADMIN']}><AdminUsuarios /></Protegida>} />

        {/* Cualquier usuario con sesión */}
        <Route
          path="solicitudes/:id"
          element={<Protegida roles={['ADOPTANTE', 'REFUGIO']}><DetalleSolicitud /></Protegida>}
        />
        <Route path="notificaciones" element={<Protegida><Notificaciones /></Protegida>} />
        <Route path="cuenta" element={<Protegida><MiCuenta /></Protegida>} />

        <Route path="*" element={<NoEncontrada />} />
      </Route>
    </Routes>
  )
}
