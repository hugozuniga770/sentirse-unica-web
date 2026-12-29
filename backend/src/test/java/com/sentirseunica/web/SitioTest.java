package com.sentirseunica.web;

import com.sentirseunica.web.catalogo.ArmadorCatalogo;
import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.catalogo.Consultorio;
import com.sentirseunica.web.catalogo.LectorCatalogo;
import com.sentirseunica.web.config.BaseDeDatosDesdeUrl;
import com.sentirseunica.web.generador.RenderizadorSitio;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** WEB-RF-30 a WEB-RF-33: generador del sitio estático y configuración. */
class SitioTest {

    private final CatalogoVista vista = ArmadorCatalogo.armar(LectorCatalogo.delClasspath());

    @Test
    @DisplayName("WEB-RF-30 · se generan las 7 páginas con su título, canonical y datos para el detalle")
    void paginas() {
        Map<String, String> p = new RenderizadorSitio("", 2026).paginas(vista);
        assertThat(p).containsOnlyKeys("index.html", "fisioterapia.html", "faciales.html", "corporales.html",
                "consultorios.html", "tratamientos.html", "clinica.html");
        assertThat(p.get("index.html"))
                .contains("<link rel=\"canonical\" href=\"https://sentirse-unica.com/\">")
                .contains("Promociones de Sentirse Única en Santa Cruz: Tirse a Bs 350 y piso pélvico a Bs 250.")
                .contains("id=\"datos-tratamientos\"")
                .contains("© 2026 Sentirse Única");
        assertThat(p.get("faciales.html")).contains("<a href=\"faciales.html\" class=\"activo\">Faciales</a>")
                .contains("<link rel=\"canonical\" href=\"https://sentirse-unica.com/faciales\">");
    }

    @Test
    @DisplayName("WEB-RF-31 · «Todos los tratamientos» muestra los 37 más la vitrina de promos y destacados")
    void todos() {
        String html = new RenderizadorSitio("", 2026).paginas(vista).get("tratamientos.html");
        long tarjetas = html.lines().filter(l -> l.contains("class=\"tarjeta aparece\"")).count();
        assertThat(tarjetas).isEqualTo(37 + 6);
        assertThat(html).contains("data-pilar=\"faciales\"");
    }

    @Test
    @DisplayName("WEB-RF-39 · el video va escondido solo en los tratamientos que tienen, sin cargar TikTok hasta tocarlo")
    void videos() {
        var paginas = new RenderizadorSitio("", 2026).paginas(vista);
        assertThat(vista.videos()).hasSize(12).allSatisfy((id, lista) -> {
            assertThat(vista.porId(id)).as(id).isNotNull();
            assertThat(lista).isNotEmpty().allSatisfy(v -> assertThat(v.tiktok()).matches("\\d{19}"));
        });
        assertThat(paginas.get("faciales.html").split("data-tiktok=", -1)).hasSize(6 + 1);
        assertThat(paginas.get("corporales.html")).contains("data-tiktok=\"7710727204837002516\"", "data-tiktok=\"7711953983199333652\"");
        assertThat(paginas.get("index.html")).contains("data-tiktok=\"7703978108088634625\"");
        paginas.values().forEach(html -> assertThat(html).doesNotContain("<iframe", "<details class=\"video\" open"));
    }

    @Test
    @DisplayName("WEB-RF-34 · cada consultorio muestra solo sus tratamientos y promociones, con el mensaje de WhatsApp para esa sede")
    void consultorios() {
        String html = new RenderizadorSitio("", 2026).paginas(vista).get("consultorios.html");
        int top = html.indexOf("id=\"top-center\""), incor = html.indexOf("id=\"incor\""), cies = html.indexOf("id=\"cies\"");
        assertThat(top).isPositive().isLessThan(incor);
        assertThat(incor).isLessThan(cies);
        String enTop = html.substring(top, incor), enIncor = html.substring(incor, cies);
        String enCies = html.substring(cies, html.indexOf("</section>", cies));
        assertThat(enTop).contains("data-ver=\"tirse\"", "data-ver=\"botox\"", "data-ver=\"piso-pelvico\"", "18:30 a 22:00");
        assertThat(enIncor).contains("data-ver=\"piso-pelvico\"", "data-ver=\"post-prostata\"", "10:30 a 12:00", "en%20Cl%C3%ADnica%20INCOR",
                        "No pagas la consulta si te haces el tratamiento")
                .doesNotContain("data-ver=\"tirse\"", "Tirse", "botox");
        assertThat(enCies).contains("Bs 180", "consultorio 315", "data-ver=\"laser-vaginal\"")
                .doesNotContain("data-ver=\"piso-pelvico\"", "Promociones aquí");
        assertThat(html.substring(html.indexOf("</section>", cies))).contains("data-ver=\"domicilio\"");
    }

    @Test
    @DisplayName("WEB-RF-35 · el buscador ofrece cada motivo solo donde se atiende, Top Center primero")
    void buscador() {
        String html = new RenderizadorSitio("", 2026).paginas(vista).get("consultorios.html");
        assertThat(opciones(html, 0)).contains("<strong>Top Center</strong>", "<strong>Clínica INCOR</strong>", "Bs 250").doesNotContain("CIES");
        assertThat(opciones(html, 1)).contains("<strong>Top Center</strong>", "Bs 350").doesNotContain("INCOR", "CIES");
        assertThat(opciones(html, 5)).contains("<strong>CIES Regional</strong>").doesNotContain("Top Center", "INCOR");
        assertThat(opciones(html, 6)).containsSubsequence("<strong>Top Center</strong>", "<strong>Clínica INCOR</strong>", "<strong>CIES Regional</strong>");
    }

    private static String opciones(String html, int i) {
        int a = html.indexOf("data-opciones=\"" + i + "\""), b = html.indexOf("data-opciones=\"" + (i + 1) + "\"");
        return html.substring(a, b > 0 ? b : html.indexOf("</section>", a));
    }

    @Test
    @DisplayName("WEB-RF-37 y 38 · todas las páginas traen el calendario y el saludo del enlace personal")
    void calendarioYSaludo() {
        new RenderizadorSitio("", 2026).paginas(vista).values().forEach(html -> assertThat(html)
                .contains("data-bot=\"https://bots-whatsapp-fbx9.onrender.com/web/59175013150\"")
                .containsOnlyOnce("id=\"calendario\"").containsOnlyOnce("id=\"saludo\""));
    }

    @Test
    @DisplayName("WEB-RF-36 · la portada y Consultorios traen el horario de cada consultorio para decir dónde está la doctora")
    void ahora() {
        var paginas = new RenderizadorSitio("", 2026).paginas(vista);
        for (String p : List.of("index.html", "consultorios.html")) {
            assertThat(paginas.get(p)).containsOnlyOnce("id=\"ahora\"")
                    .contains("data-turnos=\"1,2,3,4,5,6 18:30-22:00\"", "data-turnos=\"1,3,5 10:30-12:00\"", "data-turnos=\"1,3,5 08:00-10:00\"");
        }
        assertThat(paginas.get("tratamientos.html")).doesNotContain("id=\"ahora\"");
        Consultorio.TODOS.forEach(c -> assertThat(c.horario()).contains(c.turnos().substring(c.turnos().indexOf(' ') + 1).split("-")));
    }

    @Test
    @DisplayName("WEB-RF-32 · la URL de la API se incrusta solo si existe")
    void metaApi() {
        assertThat(new RenderizadorSitio("", 2026).paginas(vista).get("index.html"))
                .contains("<meta name=\"sentirse-api\">");
        assertThat(new RenderizadorSitio("https://api.sentirse-unica.com/", 2026).paginas(vista).get("clinica.html"))
                .contains("<meta name=\"sentirse-api\" content=\"https://api.sentirse-unica.com\">");
    }

    @Test
    @DisplayName("WEB-RF-33 · DATABASE_URL de Neon se traduce a JDBC con SSL")
    void databaseUrl() {
        Map<String, Object> p = BaseDeDatosDesdeUrl.traducir(
                "postgresql://usuario:cl%40ve@ep-algo.us-east-2.aws.neon.tech/neondb?sslmode=require&channel_binding=require");
        assertThat(p.get("spring.datasource.url")).isEqualTo("jdbc:postgresql://ep-algo.us-east-2.aws.neon.tech/neondb?sslmode=require");
        assertThat(p.get("spring.datasource.username")).isEqualTo("usuario");
        assertThat(p.get("spring.datasource.password")).isEqualTo("cl@ve");
        assertThat(BaseDeDatosDesdeUrl.traducir(null)).isEmpty();
        assertThat(BaseDeDatosDesdeUrl.traducir("postgres://u:p@host:5433/db").get("spring.datasource.url"))
                .isEqualTo("jdbc:postgresql://host:5433/db?sslmode=require");
    }
}
