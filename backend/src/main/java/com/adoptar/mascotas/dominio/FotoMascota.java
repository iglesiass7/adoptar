package com.adoptar.mascotas.dominio;

import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Una foto de una mascota (tabla fotos_mascota). Se guarda la URL de la imagen, nunca los bytes.
 * <p>
 * Solo la crea y la reemplaza {@link Mascota}: por eso el constructor no es público.
 */
@Entity
@Table(name = "fotos_mascota")
public class FotoMascota extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "mascota_id", nullable = false)
    private Mascota mascota;

    @Column(nullable = false)
    private String url;

    /** Posición de la foto: 0 es la principal. En la base es SMALLINT, por eso short. */
    @Column(nullable = false)
    private short orden;

    /** Solo para JPA. */
    protected FotoMascota() {
    }

    FotoMascota(Mascota mascota, String url, short orden) {
        this.mascota = mascota;
        this.url = url;
        this.orden = orden;
    }

    public Long getId() {
        return id;
    }

    public String getUrl() {
        return url;
    }

    public short getOrden() {
        return orden;
    }
}
