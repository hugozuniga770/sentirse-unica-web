package com.sentirseunica.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** WEB-RF-20 a WEB-RF-24: panel protegido. */
@SpringBootTest(properties = {"ADMIN_USER=prueba", "ADMIN_PASSWORD=clave-solo-para-pruebas"})
@AutoConfigureMockMvc
@DirtiesContext
class PanelTest {

    @Autowired
    MockMvc mvc;

    @Test
    @DisplayName("WEB-RF-20 · el panel pide iniciar sesión y acepta las credenciales de las variables de entorno")
    void pideLogin() throws Exception {
        mvc.perform(get("/panel")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("http://localhost/panel/entrar"));
        mvc.perform(get("/panel/entrar")).andExpect(status().isOk()).andExpect(content().string(containsString("Contraseña")));
        mvc.perform(formLogin("/panel/entrar").user("prueba").password("incorrecta")).andExpect(redirectedUrl("/panel/entrar?error"));
        mvc.perform(formLogin("/panel/entrar").user("prueba").password("clave-solo-para-pruebas")).andExpect(redirectedUrl("/panel"));
    }

    @Test
    @DisplayName("WEB-RF-21 · el inicio del panel lista el catálogo con sus cintas")
    void inicio() throws Exception {
        mvc.perform(get("/panel").with(user("prueba").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tirse (tirzepatida)")))
                .andExpect(content().string(containsString("promociones activas")));
    }

    @Test
    @DisplayName("WEB-RF-22 · editar el precio se refleja al instante en la API y en el texto del bot")
    void editarPrecio() throws Exception {
        mvc.perform(get("/panel/tratamientos/hilos-tensores").with(user("prueba").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Bs 1.200")));

        mvc.perform(post("/panel/tratamientos/hilos-tensores").with(user("prueba").roles("ADMIN")).with(csrf())
                        .param("nombre", "Hilos tensores").param("precio", "Bs 2.400").param("corto", "Lifting sin cirugía")
                        .param("puntos", "Uno\n\nDos").param("sedes", "Consultorio Top Center").param("visible", "true"))
                .andExpect(redirectedUrl("/panel"));

        mvc.perform(get("/api/tratamientos/hilos-tensores"))
                .andExpect(jsonPath("$.precio").value("Bs 2.400"))
                .andExpect(jsonPath("$.cinta").value("Destacado"))
                .andExpect(jsonPath("$.puntos.length()").value(2));
        mvc.perform(get("/api/catalogo-bot.txt")).andExpect(content().string(containsString("- Hilos tensores [DESTACADO]: Bs 2.400.")));
    }

    @Test
    @DisplayName("WEB-RF-23 · precio mal escrito: no guarda y explica el formato")
    void precioInvalido() throws Exception {
        mvc.perform(post("/panel/tratamientos/peeling").with(user("prueba").roles("ADMIN")).with(csrf())
                        .param("nombre", "Peeling").param("precio", "350 bolivianos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escribe el precio como")));
        mvc.perform(get("/api/tratamientos/peeling")).andExpect(jsonPath("$.precio").doesNotExist());
    }

    @Test
    @DisplayName("WEB-RF-24 · alternar promo/visible y exportar catalogo.json; sin CSRF no se acepta")
    void alternarYExportar() throws Exception {
        mvc.perform(post("/panel/tratamientos/masaje-relajante/alternar").with(user("prueba").roles("ADMIN")).param("que", "visible"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/panel/tratamientos/masaje-relajante/alternar").with(user("prueba").roles("ADMIN")).with(csrf()).param("que", "visible"))
                .andExpect(redirectedUrl("/panel#masaje-relajante"));
        mvc.perform(get("/api/tratamientos/masaje-relajante")).andExpect(status().isNotFound());

        mvc.perform(get("/panel/exportar/catalogo.json").with(user("prueba").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("catalogo.json")))
                .andExpect(content().string(containsString("\"visible\" : false")))
                .andExpect(content().string(containsString("\"videos\"")))
                .andExpect(content().string(containsString("\"portada\"")));
        mvc.perform(get("/panel/exportar/catalogo.json")).andExpect(status().is3xxRedirection())
                .andExpect(content().string(not(containsString("grupos"))));
    }
}
