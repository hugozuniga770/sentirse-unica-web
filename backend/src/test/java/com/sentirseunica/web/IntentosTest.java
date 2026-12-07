package com.sentirseunica.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

/** WEB-RF-25: bloqueo del inicio de sesión tras 5 intentos fallidos. */
@SpringBootTest(properties = {"ADMIN_USER=prueba", "ADMIN_PASSWORD=clave-solo-para-pruebas"})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class IntentosTest {

    private static final String CLAVE = "clave-solo-para-pruebas";

    @Autowired
    MockMvc mvc;

    private ResultActions entrar(String usuario, String clave, String ip) throws Exception {
        return mvc.perform(post("/panel/entrar").param("username", usuario).param("password", clave).with(csrf())
                .with(r -> { r.setRemoteAddr(ip); return r; }));
    }

    @Test
    @DisplayName("WEB-RF-25 · tras 5 fallos se bloquea aunque después llegue la contraseña correcta, también desde otra IP")
    void bloqueaTrasCincoFallos() throws Exception {
        for (int i = 0; i < 5; i++) {
            entrar("prueba", "mal-" + i, "10.1.1.1").andExpect(redirectedUrl("/panel/entrar?error"));
        }
        entrar("prueba", CLAVE, "10.1.1.1").andExpect(redirectedUrl("/panel/entrar?bloqueado"));
        entrar("prueba", CLAVE, "10.2.2.2").andExpect(redirectedUrl("/panel/entrar?bloqueado"));
        entrar("otro", "x", "10.1.1.1").andExpect(redirectedUrl("/panel/entrar?bloqueado"));
    }

    @Test
    @DisplayName("WEB-RF-25 · un ingreso correcto limpia el contador")
    void ingresoCorrectoLimpia() throws Exception {
        for (int vuelta = 0; vuelta < 2; vuelta++) {
            for (int i = 0; i < 4; i++) {
                entrar("prueba", "x", "10.3.3.3").andExpect(redirectedUrl("/panel/entrar?error"));
            }
            entrar("prueba", CLAVE, "10.3.3.3").andExpect(redirectedUrl("/panel"));
        }
    }
}
