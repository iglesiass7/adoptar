package com.adoptar.mascotas;

import static com.adoptar.mascotas.RefugiosDePrueba.mascota;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.adoptar.TestcontainersConfiguration;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * CU-07 y CU-08 · Buscar mascotas con filtros y ver su ficha. Las dos cosas son públicas:
 * ningún pedido de estos tests manda token.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class BuscarMascotasTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcTemplate jdbc;

    RefugiosDePrueba cuentas;

    /** Token de un refugio verificado de Quilmes, Buenos Aires. */
    String sur;

    @BeforeEach
    void preparar() throws Exception {
        RefugiosDePrueba.vaciarBase(jdbc);
        cuentas = new RefugiosDePrueba(mvc, jdbc);
        sur = cuentas.refugioVerificado("sur@refugio.org", "30-71234567-1", "Refugio Sur");
    }

    @Test
    void elCatalogoEsPublicoYMuestraSoloLasDisponibles() throws Exception {
        cuentas.publicar(sur, mascota("Lola", "PERRO", "MEDIANO", null));
        long toto = cuentas.publicar(sur, mascota("Toto", "PERRO", "GRANDE", null));
        cuentas.darDeBaja(sur, toto);

        mvc.perform(get("/api/v1/mascotas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Lola"))
                .andExpect(jsonPath("$.contenido[0].fotoPrincipal").value("https://example.com/lola.jpg"));
    }

    @Test
    void conSoloDisponiblesEnFalseMuestraTodas() throws Exception {
        cuentas.publicar(sur, mascota("Lola", "PERRO", "MEDIANO", null));
        long toto = cuentas.publicar(sur, mascota("Toto", "PERRO", "GRANDE", null));
        cuentas.darDeBaja(sur, toto);

        mvc.perform(get("/api/v1/mascotas").param("soloDisponibles", "false"))
                .andExpect(jsonPath("$.totalElementos").value(2));
    }

    @Test
    void filtraPorEspecieYTamanio() throws Exception {
        cuentas.publicar(sur, mascota("Lola", "PERRO", "MEDIANO", null));
        cuentas.publicar(sur, mascota("Toto", "PERRO", "GRANDE", null));
        cuentas.publicar(sur, mascota("Simon", "GATO", "GRANDE", null));

        mvc.perform(get("/api/v1/mascotas").param("especie", "PERRO").param("tamanio", "GRANDE"))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Toto"));
    }

    @Test
    void filtraPorProvinciaSinImportarLasMayusculas() throws Exception {
        cuentas.publicar(sur, mascota("Lola", "PERRO", "MEDIANO", null));
        cuentas.publicar(sur, mascota("Nina", "PERRO", "CHICO", null, "Mendoza", "Godoy Cruz"));

        mvc.perform(get("/api/v1/mascotas").param("provincia", "MENDOZA"))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Nina"));
    }

    @Test
    void filtraPorEdadMaxima() throws Exception {
        LocalDate hoy = LocalDate.now();
        cuentas.publicar(sur, mascota("Cachorro", "PERRO", "CHICO", hoy.minusMonths(6)));
        cuentas.publicar(sur, mascota("Adulta", "PERRO", "MEDIANO", hoy.minusYears(5)));
        cuentas.publicar(sur, mascota("SinFecha", "GATO", "CHICO", null));

        mvc.perform(get("/api/v1/mascotas").param("edadMaxAnios", "1"))
                .andExpect(jsonPath("$.totalElementos").value(1))
                .andExpect(jsonPath("$.contenido[0].nombre").value("Cachorro"));
    }

    @Test
    void paginaLosResultados() throws Exception {
        for (String nombre : List.of("Uno", "Dos", "Tres")) {
            cuentas.publicar(sur, mascota(nombre, "PERRO", "CHICO", null));
        }

        mvc.perform(get("/api/v1/mascotas").param("porPagina", "2"))
                .andExpect(jsonPath("$.contenido", hasSize(2)))
                .andExpect(jsonPath("$.totalElementos").value(3))
                .andExpect(jsonPath("$.totalPaginas").value(2));

        mvc.perform(get("/api/v1/mascotas").param("pagina", "1").param("porPagina", "2"))
                .andExpect(jsonPath("$.contenido", hasSize(1)));
    }

    @Test
    void laFichaEsPublicaYTraeFotosYRefugio() throws Exception {
        long lola = cuentas.publicar(sur, mascota("Lola", "PERRO", "MEDIANO", LocalDate.now().minusYears(2)));

        mvc.perform(get("/api/v1/mascotas/{id}", lola))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Lola"))
                .andExpect(jsonPath("$.edadAproxAnios").value(2))
                .andExpect(jsonPath("$.castrado").value(true))
                .andExpect(jsonPath("$.fotos[0]").value("https://example.com/lola.jpg"))
                .andExpect(jsonPath("$.refugio.razonSocial").value("Refugio Sur"));
    }

    @Test
    void unaMascotaQueNoExisteRespondeCon404() throws Exception {
        mvc.perform(get("/api/v1/mascotas/{id}", 999))
                .andExpect(status().isNotFound());
    }
}
