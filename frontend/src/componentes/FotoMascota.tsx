import { useState } from 'react'
import { ESPECIES, type Especie } from '../api/tipos'
import { Huella } from './Iconos'

interface Props {
  url: string | null | undefined
  nombre: string
  especie?: Especie
  className?: string
}

/**
 * Foto de la mascota. Abajo siempre hay un dibujo con la huella: se ve mientras la foto carga
 * y queda si no tiene foto o si la URL no carga (link roto, sitio caído), en lugar del ícono roto del navegador.
 */
export function FotoMascota({ url, nombre, especie, className = '' }: Props) {
  // Se guarda qué URL falló: si después cambia la URL, se vuelve a intentar
  const [urlFallida, setUrlFallida] = useState<string | null>(null)
  const hayFoto = Boolean(url) && url !== urlFallida

  return (
    <div
      className={`foto ${className}`}
      role={hayFoto ? undefined : 'img'}
      aria-label={hayFoto ? undefined : nombre ? `${nombre}, sin foto` : 'Sin foto'}
    >
      <div className="foto-vacia" aria-hidden="true">
        <Huella tamanio={40} />
        {especie && <span>{ESPECIES[especie]}</span>}
      </div>
      {url && url !== urlFallida && (
        <img src={url} alt={nombre} loading="lazy" onError={() => setUrlFallida(url)} />
      )}
    </div>
  )
}
