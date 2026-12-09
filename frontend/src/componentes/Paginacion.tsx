interface Props {
  /** Página actual, empezando en 0 (como la manda el backend) */
  pagina: number
  totalPaginas: number
  alCambiar: (pagina: number) => void
}

export function Paginacion({ pagina, totalPaginas, alCambiar }: Props) {
  if (totalPaginas <= 1) return null
  return (
    <nav className="paginacion" aria-label="Paginación">
      <button
        type="button"
        className="boton boton-secundario boton-chico"
        disabled={pagina <= 0}
        onClick={() => alCambiar(pagina - 1)}
      >
        Anterior
      </button>
      <span>
        Página {pagina + 1} de {totalPaginas}
      </span>
      <button
        type="button"
        className="boton boton-secundario boton-chico"
        disabled={pagina >= totalPaginas - 1}
        onClick={() => alCambiar(pagina + 1)}
      >
        Siguiente
      </button>
    </nav>
  )
}
