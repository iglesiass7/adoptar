// Una función por endpoint de la API, agrupadas por módulo del backend.
// Las pantallas llaman a estas funciones y nunca a fetch directamente.
import { pedir } from './cliente'
import type {
  DatosMascota,
  EstadoSolicitud,
  FiltroMascotas,
  MascotaFicha,
  MascotaResumen,
  ModalidadEntrevista,
  Notificacion,
  Pagina,
  PerfilAdoptante,
  Pregunta,
  Refugio,
  RespuestaLogin,
  ResultadoEntrevista,
  Rol,
  SolicitudDetalle,
  SolicitudResumen,
  TipoPregunta,
  Usuario,
} from './tipos'

/** Arma "?a=1&b=2" ignorando los valores vacíos */
function consulta(parametros: object): string {
  const busqueda = new URLSearchParams()
  for (const [clave, valor] of Object.entries(parametros)) {
    if (valor !== undefined && valor !== null && valor !== '') busqueda.set(clave, String(valor))
  }
  const texto = busqueda.toString()
  return texto ? `?${texto}` : ''
}

// ---- M1 · Usuarios --------------------------------------------------------
export interface DatosRegistroAdoptante {
  email: string
  password: string
  nombre: string
  telefono?: string
}

export interface DatosRegistroRefugio extends DatosRegistroAdoptante {
  razonSocial: string
  cuit: string
  descripcion?: string
  direccion?: string
  provincia: string
  localidad: string
}

export const auth = {
  ingresar: (email: string, password: string) =>
    pedir<RespuestaLogin>('POST', '/api/v1/auth/login', { email, password }),
  registrarAdoptante: (datos: DatosRegistroAdoptante) =>
    pedir<Usuario>('POST', '/api/v1/auth/registro/adoptante', datos),
  registrarRefugio: (datos: DatosRegistroRefugio) =>
    pedir<Usuario>('POST', '/api/v1/auth/registro/refugio', datos),
}

export const usuarios = {
  listar: (filtro: { rol?: Rol; pagina?: number; tamanio?: number }) =>
    pedir<Pagina<Usuario>>('GET', `/api/v1/admin/usuarios${consulta(filtro)}`),
  desactivar: (id: number) => pedir<Usuario>('POST', `/api/v1/admin/usuarios/${id}/desactivar`),
  reactivar: (id: number) => pedir<Usuario>('POST', `/api/v1/admin/usuarios/${id}/reactivar`),
}

export const cuenta = {
  ver: () => pedir<Usuario>('GET', '/api/v1/usuarios/yo'),
  editar: (datos: { nombre: string; telefono?: string }) => pedir<Usuario>('PUT', '/api/v1/usuarios/yo', datos),
  cambiarPassword: (datos: { passwordActual: string; passwordNueva: string }) =>
    pedir<void>('PUT', '/api/v1/usuarios/yo/password', datos),
  verPerfil: () => pedir<PerfilAdoptante>('GET', '/api/v1/usuarios/yo/perfil'),
  guardarPerfil: (datos: PerfilAdoptante) => pedir<PerfilAdoptante>('PUT', '/api/v1/usuarios/yo/perfil', datos),
}

// ---- M2 · Mascotas --------------------------------------------------------
export const mascotas = {
  buscar: (filtro: FiltroMascotas) => pedir<Pagina<MascotaResumen>>('GET', `/api/v1/mascotas${consulta(filtro)}`),
  ficha: (id: number | string) => pedir<MascotaFicha>('GET', `/api/v1/mascotas/${id}`),
  publicar: (datos: DatosMascota) => pedir<MascotaFicha>('POST', '/api/v1/mascotas', datos),
  editar: (id: number | string, datos: DatosMascota) => pedir<MascotaFicha>('PUT', `/api/v1/mascotas/${id}`, datos),
  darDeBaja: (id: number | string) => pedir<void>('DELETE', `/api/v1/mascotas/${id}`),
}

// ---- M3 · Cuestionario y solicitudes ------------------------------------
export interface DatosPregunta {
  texto: string
  tipo: TipoPregunta
  obligatoria: boolean
  orden: number
}

export const cuestionario = {
  delRefugio: (refugioId: number) => pedir<Pregunta[]>('GET', `/api/v1/preguntas${consulta({ refugioId })}`),
  mias: () => pedir<Pregunta[]>('GET', '/api/v1/preguntas/mias?incluirInactivas=true'),
  crear: (datos: DatosPregunta) => pedir<Pregunta>('POST', '/api/v1/preguntas', datos),
  editar: (id: number, datos: DatosPregunta) => pedir<Pregunta>('PUT', `/api/v1/preguntas/${id}`, datos),
  desactivar: (id: number) => pedir<void>('DELETE', `/api/v1/preguntas/${id}`),
}

export const solicitudes = {
  enviar: (datos: { mascotaId: number; respuestas: { preguntaId: number; valor: string }[] }) =>
    pedir<SolicitudDetalle>('POST', '/api/v1/solicitudes', datos),
  mias: (filtro: { estado?: EstadoSolicitud; pagina?: number; porPagina?: number }) =>
    pedir<Pagina<SolicitudResumen>>('GET', `/api/v1/solicitudes/mias${consulta(filtro)}`),
  recibidas: (filtro: { estado?: EstadoSolicitud; mascotaId?: number; pagina?: number; porPagina?: number }) =>
    pedir<Pagina<SolicitudResumen>>('GET', `/api/v1/solicitudes/recibidas${consulta(filtro)}`),
  detalle: (id: number | string) => pedir<SolicitudDetalle>('GET', `/api/v1/solicitudes/${id}`),
  revisar: (id: number) => pedir<SolicitudDetalle>('POST', `/api/v1/solicitudes/${id}/revisar`),
  agendarEntrevista: (id: number, datos: { fecha: string; modalidad: ModalidadEntrevista; notas?: string }) =>
    pedir<SolicitudDetalle>('POST', `/api/v1/solicitudes/${id}/entrevista`, datos),
  registrarResultado: (id: number, datos: { resultado: ResultadoEntrevista; notas?: string }) =>
    pedir<SolicitudDetalle>('PUT', `/api/v1/solicitudes/${id}/entrevista`, datos),
  aprobar: (id: number) => pedir<SolicitudDetalle>('POST', `/api/v1/solicitudes/${id}/aprobar`),
  rechazar: (id: number, motivo: string) =>
    pedir<SolicitudDetalle>('POST', `/api/v1/solicitudes/${id}/rechazar`, { motivo }),
  cancelar: (id: number) => pedir<SolicitudDetalle>('POST', `/api/v1/solicitudes/${id}/cancelar`),
  entregar: (id: number, datos: { fechaEntrega: string; observaciones?: string }) =>
    pedir<SolicitudDetalle>('POST', `/api/v1/solicitudes/${id}/entregar`, datos),
}

// ---- M4 · Refugios ----------------------------------------------------------
export const refugios = {
  perfilPublico: (id: number | string) => pedir<Refugio>('GET', `/api/v1/refugios/${id}`),
  miPerfil: () => pedir<Refugio>('GET', '/api/v1/refugios/mi-perfil'),
  pendientes: () => pedir<Refugio[]>('GET', '/api/v1/admin/refugios/pendientes'),
  verificar: (id: number) => pedir<Refugio>('PATCH', `/api/v1/admin/refugios/${id}/verificar`),
  rechazar: (id: number) => pedir<Refugio>('PATCH', `/api/v1/admin/refugios/${id}/rechazar`),
}

// ---- M5 · Notificaciones --------------------------------------------------
export const notificaciones = {
  listar: () => pedir<Notificacion[]>('GET', '/api/v1/notificaciones'),
  cantidadNoLeidas: () => pedir<number>('GET', '/api/v1/notificaciones/no-leidas/cantidad'),
  marcarLeida: (id: number) => pedir<Notificacion>('PATCH', `/api/v1/notificaciones/${id}/leida`),
  marcarTodas: () => pedir<void>('PATCH', '/api/v1/notificaciones/marcar-todas-leidas'),
  borrar: (id: number) => pedir<void>('DELETE', `/api/v1/notificaciones/${id}`),
}
