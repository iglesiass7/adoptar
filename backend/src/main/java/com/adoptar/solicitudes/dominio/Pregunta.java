package com.adoptar.solicitudes.dominio;

import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Pregunta del cuestionario de adopción propio de un refugio (tabla {@code preguntas}).
 * <p>
 * Las preguntas no se eliminan físicamente: se desactivan con {@link #desactivar()} para
 * preservar la integridad de las respuestas históricas.
 */
@Entity
@Table(name = "preguntas")
public class Pregunta extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "refugio_id", nullable = false, updatable = false)
    private Long refugioId;

    @Column(nullable = false, length = 300)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoPregunta tipo;

    @Column(nullable = false)
    private boolean obligatoria;

    @Column(nullable = false)
    private short orden;

    @Column(nullable = false)
    private boolean activa;

    /** Solo para JPA. */
    protected Pregunta() {
    }

    private Pregunta(Long refugioId, String texto, TipoPregunta tipo, boolean obligatoria, short orden) {
        this.refugioId = refugioId;
        this.texto = texto.trim();
        this.tipo = tipo;
        this.obligatoria = obligatoria;
        this.orden = orden;
        this.activa = true;
    }

    /** Crea una nueva pregunta activa para el cuestionario del refugio. */
    public static Pregunta crear(Long refugioId, String texto, TipoPregunta tipo, boolean obligatoria, short orden) {
        return new Pregunta(refugioId, texto, tipo, obligatoria, orden);
    }

    /** Actualiza el contenido, tipo, obligatoriedad y orden de la pregunta. */
    public void actualizar(String texto, TipoPregunta tipo, boolean obligatoria, short orden) {
        this.texto = texto.trim();
        this.tipo = tipo;
        this.obligatoria = obligatoria;
        this.orden = orden;
    }

    /** Baja lógica de la pregunta para que deje de pedirse en futuras solicitudes. */
    public void desactivar() {
        this.activa = false;
    }

    public boolean perteneceA(Long refugioId) {
        return this.refugioId.equals(refugioId);
    }

    public Long getId() {
        return id;
    }

    public Long getRefugioId() {
        return refugioId;
    }

    public String getTexto() {
        return texto;
    }

    public TipoPregunta getTipo() {
        return tipo;
    }

    public boolean isObligatoria() {
        return obligatoria;
    }

    public short getOrden() {
        return orden;
    }

    public boolean isActiva() {
        return activa;
    }
}
