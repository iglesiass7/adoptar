package com.adoptar.solicitudes.dominio;

/**
 * Modalidad de la entrevista previa a la aprobación (CHECK {@code ck_entrevistas_modalidad} de V1).
 */
public enum ModalidadEntrevista {
    PRESENCIAL("presencial"),
    VIDEOLLAMADA("por videollamada"),
    TELEFONICA("telefónica");

    private final String descripcion;

    ModalidadEntrevista(String descripcion) {
        this.descripcion = descripcion;
    }

    /** Cómo se lee en un aviso: "Entrevista por videollamada el …" */
    public String descripcion() {
        return descripcion;
    }
}
