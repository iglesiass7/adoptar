package com.adoptar.solicitudes;

import static org.assertj.core.api.Assertions.assertThat;

import com.adoptar.mascotas.dominio.DatosMascota;
import com.adoptar.mascotas.dominio.Especie;
import com.adoptar.mascotas.dominio.Mascota;
import com.adoptar.mascotas.dominio.Sexo;
import com.adoptar.mascotas.dominio.Tamanio;
import com.adoptar.solicitudes.dominio.compatibilidad.CriterioConvivencia;
import com.adoptar.solicitudes.dominio.compatibilidad.CriterioEspacioPorTamanio;
import com.adoptar.solicitudes.dominio.compatibilidad.CriterioUbicacion;
import com.adoptar.solicitudes.dominio.compatibilidad.EvaluacionCompatibilidad;
import com.adoptar.solicitudes.dominio.compatibilidad.EvaluadorCompatibilidad;
import com.adoptar.solicitudes.dominio.compatibilidad.ResultadoCriterio;
import com.adoptar.usuarios.dominio.TipoVivienda;
import com.adoptar.usuarios.dto.PerfilAdoptanteResponse;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Tests unitarios del patrón Strategy de compatibilidad, sin Spring ni base de datos.
 */
class CompatibilidadTest {

    private final CriterioEspacioPorTamanio criterioEspacio = new CriterioEspacioPorTamanio();
    private final CriterioUbicacion criterioUbicacion = new CriterioUbicacion();
    private final CriterioConvivencia criterioConvivencia = new CriterioConvivencia();
    private final EvaluadorCompatibilidad evaluador = new EvaluadorCompatibilidad(
            List.of(criterioEspacio, criterioUbicacion, criterioConvivencia));

    private static Mascota mascota(Tamanio tamanio, String provincia, String localidad) {
        DatosMascota datos = new DatosMascota("Toby", Especie.PERRO, "Mestizo", Sexo.MACHO, tamanio,
                LocalDate.now().minusYears(3), true, true, true, null, provincia, localidad,
                List.of("https://example.com/toby.jpg"));
        return Mascota.publicar(1L, datos);
    }

    private static PerfilAdoptanteResponse adoptante(TipoVivienda vivienda, boolean patio,
                                                     boolean otrasMascotas, String provincia, String localidad) {
        return new PerfilAdoptanteResponse(10L, LocalDate.now().minusYears(28),
                provincia, localidad, vivienda, patio, otrasMascotas);
    }

    @Test
    void compatibilidadMaximaCuandoTodoCoincide() {
        Mascota toby = mascota(Tamanio.GRANDE, "Buenos Aires", "Quilmes");
        PerfilAdoptanteResponse perfil = adoptante(TipoVivienda.CASA, true, false,
                "buenos aires", "Quilmes");

        EvaluacionCompatibilidad resultado = evaluador.evaluar(perfil, toby);

        assertThat(resultado.criterios()).hasSize(3);
        assertThat(resultado.puntajeTotal()).isEqualTo(resultado.puntajeMaximo());
        assertThat(resultado.porcentaje()).isEqualTo(100);
    }

    @Test
    void criterioEspacioDiferenciaTamanioYVivienda() {
        Mascota grande = mascota(Tamanio.GRANDE, "Buenos Aires", "Quilmes");
        Mascota chico = mascota(Tamanio.CHICO, "Buenos Aires", "Quilmes");

        ResultadoCriterio casaConPatio = criterioEspacio.evaluar(
                adoptante(TipoVivienda.CASA, true, false, "Buenos Aires", "Quilmes"), grande);
        ResultadoCriterio deptoSinPatioGrande = criterioEspacio.evaluar(
                adoptante(TipoVivienda.DEPARTAMENTO, false, false, "Buenos Aires", "Quilmes"), grande);
        ResultadoCriterio deptoSinPatioChico = criterioEspacio.evaluar(
                adoptante(TipoVivienda.DEPARTAMENTO, false, false, "Buenos Aires", "Quilmes"), chico);

        assertThat(casaConPatio.puntaje()).isEqualTo(casaConPatio.maximo());
        assertThat(deptoSinPatioGrande.puntaje()).isLessThan(casaConPatio.puntaje());
        assertThat(deptoSinPatioChico.puntaje()).isEqualTo(deptoSinPatioChico.maximo());
    }

    @Test
    void criterioUbicacionPuntuaLocalidadProvinciaODistintaProvincia() {
        Mascota toby = mascota(Tamanio.MEDIANO, "Buenos Aires", "Quilmes");

        int mismaLocalidad = criterioUbicacion.evaluar(
                adoptante(TipoVivienda.CASA, true, false, "Buenos Aires", "quilmes"), toby).puntaje();
        int mismaProvincia = criterioUbicacion.evaluar(
                adoptante(TipoVivienda.CASA, true, false, "Buenos Aires", "La Plata"), toby).puntaje();
        int otraProvincia = criterioUbicacion.evaluar(
                adoptante(TipoVivienda.CASA, true, false, "Córdoba", "Córdoba"), toby).puntaje();

        assertThat(mismaLocalidad).isGreaterThan(mismaProvincia);
        assertThat(mismaProvincia).isGreaterThan(otraProvincia);
    }

    @Test
    void criterioConvivenciaReducePuntajeSiHayOtrasMascotas() {
        Mascota toby = mascota(Tamanio.MEDIANO, "Buenos Aires", "Quilmes");

        ResultadoCriterio sinOtras = criterioConvivencia.evaluar(
                adoptante(TipoVivienda.CASA, true, false, "Buenos Aires", "Quilmes"), toby);
        ResultadoCriterio conOtras = criterioConvivencia.evaluar(
                adoptante(TipoVivienda.CASA, true, true, "Buenos Aires", "Quilmes"), toby);

        assertThat(sinOtras.puntaje()).isGreaterThan(conOtras.puntaje());
        assertThat(conOtras.observacion()).contains("Toby");
    }

    @Test
    void evaluadorCalculaPorcentajeProporcionalEnCasoIntermedio() {
        Mascota grande = mascota(Tamanio.GRANDE, "Buenos Aires", "Quilmes");
        PerfilAdoptanteResponse perfil = adoptante(TipoVivienda.DEPARTAMENTO, false, true,
                "Córdoba", "Córdoba");

        EvaluacionCompatibilidad resultado = evaluador.evaluar(perfil, grande);

        assertThat(resultado.puntajeTotal()).isEqualTo(10 + 5 + 15);
        assertThat(resultado.puntajeMaximo()).isEqualTo(100);
        assertThat(resultado.porcentaje()).isEqualTo(30);
    }
}
