package com.adoptar.mascotas.repository;

import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.EstadoMascota;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import com.adoptar.mascotas.dto.FiltroMascotas;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

/**
 * Filtros del catálogo con el patrón Specification.
 * <p>
 * Cada criterio es una pieza chica y reutilizable ({@link #deEspecie}, {@link #enProvincia}, ...),
 * y {@link #segun} combina solo las que vinieron cargadas. Sin esto, 7 filtros opcionales serían
 * 128 combinaciones de queries, o una sola query llena de "(:x IS NULL OR ...)".
 */
public final class MascotaSpecs {

    private MascotaSpecs() {
    }

    /** Arma la búsqueda con los filtros que vinieron. Los que están vacíos no se aplican. */
    public static Specification<Mascota> segun(FiltroMascotas filtro) {
        Specification<Mascota> busqueda = todas();
        if (filtro.soloDisponibles()) {
            busqueda = busqueda.and(enEstado(EstadoMascota.DISPONIBLE));
        }
        if (filtro.especie() != null) {
            busqueda = busqueda.and(deEspecie(filtro.especie()));
        }
        if (filtro.tamanio() != null) {
            busqueda = busqueda.and(deTamanio(filtro.tamanio()));
        }
        if (filtro.sexo() != null) {
            busqueda = busqueda.and(deSexo(filtro.sexo()));
        }
        if (filtro.provincia() != null && !filtro.provincia().isBlank()) {
            busqueda = busqueda.and(enProvincia(filtro.provincia()));
        }
        if (filtro.edadMaxAnios() != null) {
            busqueda = busqueda.and(conEdadMaxima(filtro.edadMaxAnios()));
        }
        if (filtro.refugioId() != null) {
            busqueda = busqueda.and(delRefugio(filtro.refugioId()));
        }
        return busqueda;
    }

    /** Punto de partida: no filtra nada. */
    public static Specification<Mascota> todas() {
        return (mascota, consulta, cb) -> cb.conjunction();
    }

    public static Specification<Mascota> enEstado(EstadoMascota estado) {
        return (mascota, consulta, cb) -> cb.equal(mascota.get("estado"), estado);
    }

    public static Specification<Mascota> deEspecie(Especie especie) {
        return (mascota, consulta, cb) -> cb.equal(mascota.get("especie"), especie);
    }

    public static Specification<Mascota> deTamanio(Tamanio tamanio) {
        return (mascota, consulta, cb) -> cb.equal(mascota.get("tamanio"), tamanio);
    }

    public static Specification<Mascota> deSexo(Sexo sexo) {
        return (mascota, consulta, cb) -> cb.equal(mascota.get("sexo"), sexo);
    }

    /** Sin distinguir mayúsculas: "buenos aires" encuentra "Buenos Aires". */
    public static Specification<Mascota> enProvincia(String provincia) {
        String buscada = provincia.trim().toLowerCase(Locale.ROOT);
        return (mascota, consulta, cb) -> cb.equal(cb.lower(mascota.<String>get("provincia")), buscada);
    }

    /**
     * Edad en años cumplidos menor o igual a la pedida.
     * Ejemplo con 2: entra una mascota de 2 años y 11 meses, pero no una de 3 años recién cumplidos.
     * Eso es lo mismo que "nació después de hoy menos (2 + 1) años".
     */
    public static Specification<Mascota> conEdadMaxima(int anios) {
        LocalDate nacidaDespuesDe = LocalDate.now().minusYears(anios + 1L);
        return (mascota, consulta, cb) -> cb.greaterThan(mascota.<LocalDate>get("fechaNacAprox"), nacidaDespuesDe);
    }

    public static Specification<Mascota> delRefugio(Long refugioId) {
        return (mascota, consulta, cb) -> cb.equal(mascota.get("refugioId"), refugioId);
    }
}
