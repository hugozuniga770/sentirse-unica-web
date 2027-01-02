package com.sentirseunica.web;

import com.sentirseunica.web.dominio.Repositorios.ReservaRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** WEB-RF-10 a WEB-RF-15: API pública. */
// Base propia: PanelTest cambia el catálogo y las clases corren en cualquier orden
@SpringBootTest(properties = {"sentirse.reservas.maximo-por-minuto=3", "spring.datasource.url=jdbc:h2:mem:api;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@DirtiesContext
class ApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    ReservaRepositorio reservas;

    @BeforeEach
    void limpiar() {
        reservas.deleteAll();
    }

    @Test
    @DisplayName("WEB-RF-10 · GET /api/tratamientos devuelve el catálogo en el orden de la web")
    void tratamientos() throws Exception {
        mvc.perform(get("/api/tratamientos"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", containsString("max-age=300")))
                .andExpect(jsonPath("$", hasSize(37)))
                .andExpect(jsonPath("$[0].id").value("piso-pelvico"))
                .andExpect(jsonPath("$[0].cinta").value("Promo"))
                .andExpect(jsonPath("$[0].whatsapp", startsWith("https://wa.me/59175013150?text=")));
        mvc.perform(get("/api/tratamientos/tirse")).andExpect(jsonPath("$.precio").value("Bs 350"));
        mvc.perform(get("/api/tratamientos/no-existe")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("WEB-RF-11 · /api/catalogo agrupa y trae promociones y vitrina")
    void catalogo() throws Exception {
        mvc.perform(get("/api/catalogo"))
                .andExpect(jsonPath("$.grupos", hasSize(5)))
                .andExpect(jsonPath("$.promociones[0].tratamiento.id").value("tirse"))
                .andExpect(jsonPath("$.vitrina", hasSize(6)));
    }

    @Test
    @DisplayName("WEB-RF-12 · /api/catalogo-bot.txt da el texto para el bot en UTF-8")
    void textoBot() throws Exception {
        mvc.perform(get("/api/catalogo-bot.txt"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andExpect(content().encoding("UTF-8"))
                .andExpect(content().string(containsString("Tirse (tirzepatida) [PROMOCIÓN]: Bs 350")));
    }

    @Test
    @DisplayName("WEB-RF-13 · POST /api/reservas guarda la copia (JSON o text/plain de sendBeacon)")
    void reservas() throws Exception {
        String cuerpo = """
                {"nombre":"Carla Rojas","sede":"Top Center","dia":"viernes","tratamientos":["tirse","botox","inventado"],"origen":"carrito"}""";
        mvc.perform(post("/api/reservas").contentType(MediaType.TEXT_PLAIN).content(cuerpo).with(r -> {
                    r.setRemoteAddr("10.0.0.1");
                    return r;
                }))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("NUEVA"));
        var guardada = reservas.findAll().getFirst();
        org.assertj.core.api.Assertions.assertThat(guardada.getDetalle())
                .isEqualTo("Tirse (tirzepatida) · Bs 350\nAplicación de bótox · Bs 2.100");

        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("{\"sede\":\"Top Center\"}")
                        .with(r -> { r.setRemoteAddr("10.0.0.2"); return r; }))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Falta el nombre"));
        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content("{no es json")
                        .with(r -> { r.setRemoteAddr("10.0.0.2"); return r; }))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("WEB-RF-14 · límite de envíos por IP")
    void limite() throws Exception {
        String cuerpo = "{\"nombre\":\"Spam\"}";
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                    .with(r -> { r.setRemoteAddr("10.9.9.9"); return r; })).andExpect(status().isCreated());
        }
        mvc.perform(post("/api/reservas").contentType(MediaType.APPLICATION_JSON).content(cuerpo)
                .with(r -> { r.setRemoteAddr("10.9.9.9"); return r; })).andExpect(status().isTooManyRequests());
    }

    @Test
    @DisplayName("WEB-RF-15 · CORS solo para los dominios de la web; salud responde ok")
    void corsYSalud() throws Exception {
        mvc.perform(options("/api/reservas").header("Origin", "https://sentirse-unica.com")
                        .header("Access-Control-Request-Method", "POST").header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://sentirse-unica.com"));
        mvc.perform(get("/api/tratamientos").header("Origin", "https://sitio-ajeno.com"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/salud")).andExpect(jsonPath("$.estado").value("ok")).andExpect(jsonPath("$.tratamientos").value(37));
        mvc.perform(get("/")).andExpect(status().is3xxRedirection());
    }
}
