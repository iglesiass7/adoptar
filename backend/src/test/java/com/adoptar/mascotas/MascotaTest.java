package com.adoptar.mascotas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.adoptar.mascotas.dominio.CambioDeEstadoInvalidoException;
import com.adoptar.mascotas.dominio.DatosMascota;
import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.EstadoMascota;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.MascotaSinFotoException;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Reglas de la entidad Mascota, sin Spring ni base de datos: son objetos comunes, así que
 * estos tests corren al instante y no necesitan Docker.
 */
class MascotaTest {

    static final Long REFUGIO = 1L;

    private static DatosMascota datos(List<String> fotos) {
        return new DatosMascota("Lola", Especie.PERRO, "Mestiza", Sexo.HEMBRA, Tamanio.MEDIANO,
                LocalDate.now().minusYears(2), true, true, true, null, "Buenos Aires", "Quilmes", fotos);
    }

    private static Mascota lola() {
        return Mascota.publicar(REFUGIO, datos(List.of("https://example.com/lola.jpg")));
    }

    @Test
    void naceDisponible() {
        assertThat(lola().getEstado()).isEqualTo(EstadoMascota.DISPONIBLE);
    }

    @Test
    void sinFotosNoSePuedePublicar() {
        assertThatThrownBy(() -> Mascota.publicar(REFUGIO, datos(List.of())))
                .isInstanceOf(MascotaSinFotoException.class);
    }

    @Test
    void recorreElCaminoCompletoDeUnaAdopcion() {
        Mascota lola = lola();
        lola.reservar();
        lola.marcarAdoptada();
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.ADOPTADA);
    }

    @Test
    void noSePuedeAdoptarSinReservarAntes() {
        Mascota lola = lola();
        assertThatThrownBy(lola::marcarAdoptada).isInstanceOf(CambioDeEstadoInvalidoException.class);
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.DISPONIBLE);
    }

    @Test
    void siSeCaeLaAdopcionVuelveAEstarDisponible() {
        Mascota lola = lola();
        lola.reservar();
        lola.liberar();
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.DISPONIBLE);
    }

    @Test
    void unaMascotaAdoptadaNoSePuedeDarDeBaja() {
        Mascota lola = lola();
        lola.reservar();
        lola.marcarAdoptada();
        assertThatThrownBy(lola::darDeBaja).isInstanceOf(CambioDeEstadoInvalidoException.class);
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.ADOPTADA);
    }

    @Test
    void darDeBajaDosVecesNoCambiaNada() {
        Mascota lola = lola();
        assertThat(lola.darDeBaja()).isTrue();
        assertThat(lola.darDeBaja()).isFalse();
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.NO_DISPONIBLE);
    }

    @Test
    void unaMascotaDadaDeBajaNoSePuedeReservar() {
        Mascota lola = lola();
        lola.darDeBaja();
        assertThatThrownBy(lola::reservar).isInstanceOf(CambioDeEstadoInvalidoException.class);
    }

    @Test
    void editarReemplazaLosDatosPeroNoCambiaElEstado() {
        Mascota lola = lola();
        lola.reservar();
        lola.actualizar(datos(List.of("https://example.com/otra.jpg")));
        assertThat(lola.getEstado()).isEqualTo(EstadoMascota.RESERVADA);
        assertThat(lola.urlsDeFotos()).containsExactly("https://example.com/otra.jpg");
    }

    @Test
    void calculaLaEdadEnAniosCumplidos() {
        assertThat(lola().edadAproxEnAnios()).isEqualTo(2);
    }

    @Test
    void perteneceSoloAlRefugioQueLaPublico() {
        Mascota lola = lola();
        assertThat(lola.perteneceA(REFUGIO)).isTrue();
        assertThat(lola.perteneceA(2L)).isFalse();
    }
}
