// Tipos de los datos que manda y recibe la API (los mismos nombres que los DTO del backend)
// y los textos para mostrar cada valor en pantalla.

// ---- Valores fijos (enums del backend) ----------------------------------
export type Rol = 'ADOPTANTE' | 'REFUGIO' | 'ADMIN'
export type Especie = 'PERRO' | 'GATO' | 'OTRO'
export type Sexo = 'MACHO' | 'HEMBRA'
export type Tamanio = 'CHICO' | 'MEDIANO' | 'GRANDE'
export type EstadoMascota = 'DISPONIBLE' | 'RESERVADA' | 'ADOPTADA' | 'NO_DISPONIBLE'
export type TipoVivienda = 'CASA' | 'DEPARTAMENTO' | 'PH' | 'OTRO'
export type EstadoVerificacion = 'PENDIENTE' | 'VERIFICADO' | 'RECHAZADO'
export type TipoPregunta = 'TEXTO' | 'SI_NO' | 'NUMERO'
export type ModalidadEntrevista = 'PRESENCIAL' | 'VIDEOLLAMADA' | 'TELEFONICA'
export type ResultadoEntrevista = 'FAVORABLE' | 'DESFAVORABLE'
export type EstadoSolicitud =
  | 'ENVIADA'
  | 'EN_REVISION'
  | 'ENTREVISTA'
  | 'APROBADA'
  | 'COMPLETADA'
  | 'RECHAZADA'
  | 'CANCELADA'
  | 'EXPIRADA'

// ---- Datos ----------------------------------------------------------------
/** Listado paginado: lo devuelven el catálogo y los listados de solicitudes */
export interface Pagina<T> {
  contenido: T[]
  pagina: number
  tamanio: number
  totalElementos: number
  totalPaginas: number
}

export interface Usuario {
  id: number
  email: string
  nombre: string
  telefono: string | null
  rol: Rol
  activo: boolean
}

export interface RespuestaLogin {
  token: string
  tipo: string
  expiraEn: string
  usuario: Usuario
}

export interface PerfilAdoptante {
  usuarioId?: number
  fechaNacimiento: string
  provincia: string
  localidad: string
  tipoVivienda: TipoVivienda
  tienePatio: boolean
  otrasMascotas: boolean
}

export interface MascotaResumen {
  id: number
  nombre: string
  especie: Especie
  sexo: Sexo
  tamanio: Tamanio
  edadAproxAnios: number | null
  provincia: string
  localidad: string
  estado: EstadoMascota
  fotoPrincipal: string | null
}

export interface MascotaFicha {
  id: number
  nombre: string
  especie: Especie
  raza: string | null
  sexo: Sexo
  tamanio: Tamanio
  fechaNacAprox: string | null
  edadAproxAnios: number | null
  castrado: boolean
  vacunado: boolean
  desparasitado: boolean
  descripcion: string | null
  provincia: string
  localidad: string
  estado: EstadoMascota
  fotos: string[]
  refugio: { id: number; razonSocial: string }
  fechaPublicacion: string
}

/** Lo que se manda para publicar o editar una mascota */
export interface DatosMascota {
  nombre: string
  especie: Especie
  raza: string
  sexo: Sexo
  tamanio: Tamanio
  fechaNacAprox: string | null
  castrado: boolean
  vacunado: boolean
  desparasitado: boolean
  descripcion: string
  provincia: string
  localidad: string
  fotos: string[]
}

export interface FiltroMascotas {
  especie?: Especie
  tamanio?: Tamanio
  sexo?: Sexo
  provincia?: string
  edadMaxAnios?: number
  refugioId?: number
  soloDisponibles?: boolean
  pagina?: number
  porPagina?: number
}

export interface Refugio {
  usuarioId: number
  razonSocial: string
  cuit: string
  direccion: string | null
  descripcion: string | null
  provincia: string
  localidad: string
  estadoVerificacion: EstadoVerificacion
}

export interface Pregunta {
  id: number
  refugioId: number
  texto: string
  tipo: TipoPregunta
  obligatoria: boolean
  orden: number
  activa: boolean
}

export interface SolicitudResumen {
  id: number
  mascotaId: number
  nombreMascota: string
  refugioId: number
  adoptanteId: number
  nombreAdoptante: string
  estado: EstadoSolicitud
  createdAt: string
  fechaDecision: string | null
}

export interface CriterioCompatibilidad {
  nombre: string
  puntaje: number
  maximo: number
  observacion: string
}

export interface Compatibilidad {
  puntajeTotal: number
  puntajeMaximo: number
  porcentaje: number
  criterios: CriterioCompatibilidad[]
}

export interface SolicitudDetalle {
  id: number
  mascotaId: number
  nombreMascota: string
  refugioId: number
  adoptanteId: number
  adoptante: { id: number; nombre: string; email: string; telefono: string | null }
  estado: EstadoSolicitud
  motivoRechazo: string | null
  fechaDecision: string | null
  createdAt: string
  respuestas: { preguntaId: number; preguntaTexto: string; tipo: TipoPregunta; valor: string }[]
  entrevista: {
    id: number
    fecha: string
    modalidad: ModalidadEntrevista
    notas: string | null
    resultado: ResultadoEntrevista | null
  } | null
  adopcion: { id: number; fechaEntrega: string; observaciones: string | null } | null
  compatibilidad: Compatibilidad | null
}

export interface Notificacion {
  id: number
  usuarioId: number
  tipo: string
  mensaje: string
  leida: boolean
  fechaCreacion: string
}

// ---- Textos para mostrar ------------------------------------------------
export const ROLES: Record<Rol, string> = { ADOPTANTE: 'Adoptante', REFUGIO: 'Refugio', ADMIN: 'Administración' }
export const ESPECIES: Record<Especie, string> = { PERRO: 'Perro', GATO: 'Gato', OTRO: 'Otro' }
export const SEXOS: Record<Sexo, string> = { MACHO: 'Macho', HEMBRA: 'Hembra' }
export const TAMANIOS: Record<Tamanio, string> = { CHICO: 'Chico', MEDIANO: 'Mediano', GRANDE: 'Grande' }
export const VIVIENDAS: Record<TipoVivienda, string> = {
  CASA: 'Casa',
  DEPARTAMENTO: 'Departamento',
  PH: 'PH',
  OTRO: 'Otro',
}
export const ESTADOS_MASCOTA: Record<EstadoMascota, string> = {
  DISPONIBLE: 'Disponible',
  RESERVADA: 'Reservada',
  ADOPTADA: 'Adoptada',
  NO_DISPONIBLE: 'Dada de baja',
}
export const ESTADOS_SOLICITUD: Record<EstadoSolicitud, string> = {
  ENVIADA: 'Enviada',
  EN_REVISION: 'En revisión',
  ENTREVISTA: 'Entrevista',
  APROBADA: 'Aprobada',
  COMPLETADA: 'Adopción concretada',
  RECHAZADA: 'Rechazada',
  CANCELADA: 'Cancelada',
  EXPIRADA: 'Vencida',
}
export const VERIFICACION: Record<EstadoVerificacion, string> = {
  PENDIENTE: 'Pendiente de verificación',
  VERIFICADO: 'Verificado',
  RECHAZADO: 'Rechazado',
}
export const TIPOS_PREGUNTA: Record<TipoPregunta, string> = {
  TEXTO: 'Texto libre',
  SI_NO: 'Sí / No',
  NUMERO: 'Número',
}
export const MODALIDADES: Record<ModalidadEntrevista, string> = {
  PRESENCIAL: 'Presencial',
  VIDEOLLAMADA: 'Videollamada',
  TELEFONICA: 'Telefónica',
}
export const RESULTADOS: Record<ResultadoEntrevista, string> = {
  FAVORABLE: 'Favorable',
  DESFAVORABLE: 'Desfavorable',
}

/** Estados en los que una solicitud sigue "en curso" (igual que EstadoSolicitud.ACTIVAS del backend) */
export const SOLICITUD_ACTIVA: EstadoSolicitud[] = ['ENVIADA', 'EN_REVISION', 'ENTREVISTA', 'APROBADA']

/** Las 24 jurisdicciones, escritas siempre igual: así el filtro por provincia encuentra coincidencias */
export const PROVINCIAS = [
  'Buenos Aires',
  'Ciudad Autónoma de Buenos Aires',
  'Catamarca',
  'Chaco',
  'Chubut',
  'Córdoba',
  'Corrientes',
  'Entre Ríos',
  'Formosa',
  'Jujuy',
  'La Pampa',
  'La Rioja',
  'Mendoza',
  'Misiones',
  'Neuquén',
  'Río Negro',
  'Salta',
  'San Juan',
  'San Luis',
  'Santa Cruz',
  'Santa Fe',
  'Santiago del Estero',
  'Tierra del Fuego',
  'Tucumán',
]
