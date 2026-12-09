// Aviso entre pantallas: cuando se leen o borran notificaciones, la campanita del encabezado
// se entera y vuelve a consultar cuántas quedan sin leer.
export const EVENTO_NOTIFICACIONES = 'adoptar:notificaciones'

export function avisarCambioEnNotificaciones() {
  window.dispatchEvent(new Event(EVENTO_NOTIFICACIONES))
}
