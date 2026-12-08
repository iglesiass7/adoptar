package com.adoptar.mascotas.dominio;

import com.adoptar.shared.EntidadAuditada;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.BatchSize;

/**
 * Una mascota publicada por un refugio (tabla mascotas).
 * <p>
 * El estado no se setea desde afuera: cambia solo con sus transiciones ({@link #reservar()},
 * {@link #marcarAdoptada()}, {@link #liberar()}, {@link #darDeBaja()}), que validan el ciclo de
 * vida contra {@link EstadoMascota}. Las reglas de la mascota viven acá, no en el service.
 */
@Entity
@Table(name = "mascotas")
public class Mascota extends EntidadAuditada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Refugio que la publicó (su usuario_id en la tabla refugios). No cambia nunca. */
    @Column(name = "refugio_id", nullable = false, updatable = false)
    private Long refugioId;

    @Column(nullable = false)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Especie especie;

    private String raza;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sexo sexo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Tamanio tamanio;

    @Column(name = "fecha_nac_aprox")
    private LocalDate fechaNacAprox;

    @Column(nullable = false)
    private boolean castrado;

    @Column(nullable = false)
    private boolean vacunado;

    @Column(nullable = false)
    private boolean desparasitado;

    private String descripcion;

    /** Dónde está la mascota. Puede no ser la del refugio (por ejemplo, un hogar de tránsito). */
    @Column(nullable = false)
    private String provincia;

    @Column(nullable = false)
    private String localidad;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EstadoMascota estado;

    /*
     * @BatchSize evita el problema "N+1": al listar 20 mascotas, Hibernate trae las fotos de
     * todas en una sola consulta, en vez de hacer una consulta más por cada mascota.
     */
    @OneToMany(mappedBy = "mascota", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    @BatchSize(size = 100)
    private List<FotoMascota> fotos = new ArrayList<>();

    /** Solo para JPA. */
    protected Mascota() {
    }

    private Mascota(Long refugioId, DatosMascota datos) {
        this.refugioId = refugioId;
        this.estado = EstadoMascota.DISPONIBLE;
        aplicar(datos);
    }

    /**
     * CU-06 · Publica una mascota nueva: siempre nace DISPONIBLE.
     * Que el refugio esté verificado (regla 11) lo controla el service, que es quien conoce al refugio.
     *
     * @throws MascotaSinFotoException si no trae ninguna foto (regla 13)
     */
    public static Mascota publicar(Long refugioId, DatosMascota datos) {
        return new Mascota(refugioId, datos);
    }

    /**
     * CU-09 · Reemplaza todos los datos por los nuevos, incluidas las fotos. El estado no cambia.
     *
     * @throws MascotaSinFotoException si no trae ninguna foto (regla 13)
     */
    public void actualizar(DatosMascota datos) {
        aplicar(datos);
    }

    /** Regla 7: cuando se aprueba una solicitud, la mascota queda reservada. Lo va a usar M3. */
    public void reservar() {
        cambiarA(EstadoMascota.RESERVADA);
    }

    /** Regla 8: cuando se registra la entrega, la mascota queda adoptada. Solo desde RESERVADA. */
    public void marcarAdoptada() {
        cambiarA(EstadoMascota.ADOPTADA);
    }

    /** Regla 9: si la adopción aprobada se cae antes de la entrega, vuelve a estar disponible. */
    public void liberar() {
        cambiarA(EstadoMascota.DISPONIBLE);
    }

    /**
     * CU-10 · Baja lógica (regla 12): no se borra, pasa a NO_DISPONIBLE y sale del catálogo.
     * Si ya estaba dada de baja no hace nada. Una mascota ADOPTADA no se puede dar de baja:
     * su historia tiene que quedar.
     *
     * @return true si cambió de estado; false si ya estaba dada de baja
     * @throws CambioDeEstadoInvalidoException si la mascota ya fue adoptada
     */
    public boolean darDeBaja() {
        if (estado == EstadoMascota.NO_DISPONIBLE) {
            return false;
        }
        cambiarA(EstadoMascota.NO_DISPONIBLE);
        return true;
    }

    public boolean perteneceA(Long refugioId) {
        return this.refugioId.equals(refugioId);
    }

    /** Edad aproximada en años cumplidos, o null si no se conoce la fecha de nacimiento. */
    public Integer edadAproxEnAnios() {
        return fechaNacAprox == null ? null : Period.between(fechaNacAprox, LocalDate.now()).getYears();
    }

    /** Las URL de las fotos, en orden. La primera es la principal. */
    public List<String> urlsDeFotos() {
        return fotos.stream().map(FotoMascota::getUrl).toList();
    }

    /** El único lugar donde cambia el estado: valida la transición contra EstadoMascota. */
    private void cambiarA(EstadoMascota destino) {
        if (!estado.puedePasarA(destino)) {
            throw new CambioDeEstadoInvalidoException(estado, destino);
        }
        this.estado = destino;
    }

    private void aplicar(DatosMascota datos) {
        if (datos.fotos() == null || datos.fotos().isEmpty()) {
            throw new MascotaSinFotoException();
        }
        this.nombre = datos.nombre().trim();
        this.especie = datos.especie();
        this.raza = datos.raza();
        this.sexo = datos.sexo();
        this.tamanio = datos.tamanio();
        this.fechaNacAprox = datos.fechaNacAprox();
        this.castrado = datos.castrado();
        this.vacunado = datos.vacunado();
        this.desparasitado = datos.desparasitado();
        this.descripcion = datos.descripcion();
        this.provincia = datos.provincia().trim();
        this.localidad = datos.localidad().trim();
        reemplazarFotos(datos.fotos());
    }

    private void reemplazarFotos(List<String> urls) {
        fotos.clear();
        for (int i = 0; i < urls.size(); i++) {
            fotos.add(new FotoMascota(this, urls.get(i).trim(), (short) i));
        }
    }

    public Long getId() {
        return id;
    }

    public Long getRefugioId() {
        return refugioId;
    }

    public String getNombre() {
        return nombre;
    }

    public Especie getEspecie() {
        return especie;
    }

    public String getRaza() {
        return raza;
    }

    public Sexo getSexo() {
        return sexo;
    }

    public Tamanio getTamanio() {
        return tamanio;
    }

    public LocalDate getFechaNacAprox() {
        return fechaNacAprox;
    }

    public boolean isCastrado() {
        return castrado;
    }

    public boolean isVacunado() {
        return vacunado;
    }

    public boolean isDesparasitado() {
        return desparasitado;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getProvincia() {
        return provincia;
    }

    public String getLocalidad() {
        return localidad;
    }

    public EstadoMascota getEstado() {
        return estado;
    }
}
