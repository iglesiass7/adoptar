// Etiquetas de color para los estados (mascota, solicitud, verificación del refugio).
import {
  ESTADOS_MASCOTA,
  ESTADOS_SOLICITUD,
  VERIFICACION,
  type EstadoMascota,
  type EstadoSolicitud,
  type EstadoVerificacion,
} from '../api/tipos'

type Color = 'ok' | 'aviso' | 'error' | 'neutro' | 'acento' | 'info'

const COLOR_MASCOTA: Record<EstadoMascota, Color> = {
  DISPONIBLE: 'ok',
  RESERVADA: 'aviso',
  ADOPTADA: 'acento',
  NO_DISPONIBLE: 'neutro',
}

const COLOR_SOLICITUD: Record<EstadoSolicitud, Color> = {
  ENVIADA: 'info',
  EN_REVISION: 'aviso',
  ENTREVISTA: 'aviso',
  APROBADA: 'ok',
  COMPLETADA: 'acento',
  RECHAZADA: 'error',
  CANCELADA: 'neutro',
  EXPIRADA: 'neutro',
}

const COLOR_VERIFICACION: Record<EstadoVerificacion, Color> = {
  PENDIENTE: 'aviso',
  VERIFICADO: 'ok',
  RECHAZADO: 'error',
}

export function Insignia({ color, texto }: { color: Color; texto: string }) {
  return <span className={`insignia insignia-${color}`}>{texto}</span>
}

export function InsigniaMascota({ estado }: { estado: EstadoMascota }) {
  return <Insignia color={COLOR_MASCOTA[estado]} texto={ESTADOS_MASCOTA[estado]} />
}

export function InsigniaSolicitud({ estado }: { estado: EstadoSolicitud }) {
  return <Insignia color={COLOR_SOLICITUD[estado]} texto={ESTADOS_SOLICITUD[estado]} />
}

export function InsigniaVerificacion({ estado }: { estado: EstadoVerificacion }) {
  return <Insignia color={COLOR_VERIFICACION[estado]} texto={VERIFICACION[estado]} />
}
