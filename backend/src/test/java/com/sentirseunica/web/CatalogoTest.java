package com.sentirseunica.web;

import com.sentirseunica.web.catalogo.ArmadorCatalogo;
import com.sentirseunica.web.catalogo.CatalogoArchivo;
import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.catalogo.CatalogoVista.TratamientoVista;
import com.sentirseunica.web.catalogo.LectorCatalogo;
import com.sentirseunica.web.catalogo.Precios;
import com.sentirseunica.web.catalogo.TextoBot;
import com.sentirseunica.web.catalogo.WhatsApp;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** WEB-RF-01 a WEB-RF-06: reglas del catálogo, sin Spring. */
class CatalogoTest {

    private final CatalogoArchivo archivo = LectorCatalogo.delClasspath();
    private final CatalogoVista vista = ArmadorCatalogo.armar(archivo);

    @Test
    @DisplayName("WEB-RF-01 · el catálogo trae los 37 tratamientos en 5 grupos y 3 pilares")
    void catalogoCompleto() {
        assertThat(vista.grupos()).hasSize(5);
        assertThat(vista.todos()).hasSize(37);
        assertThat(vista.pilares()).containsOnlyKeys("fisioterapia", "faciales", "corporales");
        assertThat(vista.todos()).extracting(TratamientoVista::id).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("WEB-RF-02 · en cada grupo: promociones primero y después del más caro al más barato")
    void ordenPromosYPrecio() {
        for (CatalogoVista.GrupoVista g : vista.grupos()) {
            List<TratamientoVista> ts = g.tratamientos();
            for (int i = 1; i < ts.size(); i++) {
                TratamientoVista a = ts.get(i - 1);
                TratamientoVista b = ts.get(i);
                if (a.esPromo() == b.esPromo()) {
                    assertThat(a.monto()).as(g.id() + ": " + a.id() + " antes de " + b.id()).isGreaterThanOrEqualTo(b.monto());
                } else {
                    assertThat(a.esPromo()).as("la promo va primero en " + g.id()).isTrue();
                }
            }
        }
        assertThat(vista.dePilar("faciales").getFirst().tratamientos().getFirst().id()).isEqualTo("rejuvenecimiento");
    }

    @Test
    @DisplayName("WEB-RF-03 · cintas: Promo para promociones y Destacado desde Bs 2.000")
    void cintas() {
        assertThat(vista.porId("tirse").cinta()).isEqualTo("Promo");
        assertThat(vista.porId("piso-pelvico").cinta()).isEqualTo("Promo");
        assertThat(vista.porId("botox").cinta()).isEqualTo("Destacado");          // Bs 2.100
        assertThat(vista.porId("hilos-tensores").cinta()).isNull();               // Bs 1.200
        assertThat(vista.vitrina()).extracting(TratamientoVista::id)
                .containsExactly("tirse", "piso-pelvico", "rejuvenecimiento", "acido-hialuronico", "relleno-ojeras", "botox");
    }

    @Test
    @DisplayName("WEB-RF-04 · «Lo quiero» abre WhatsApp con el tratamiento y su precio")
    void enlaceLoQuiero() {
        TratamientoVista tirse = vista.porId("tirse");
        assertThat(tirse.mensajeLoQuiero())
                .isEqualTo("Hola, vi en la página web y quiero: Tirse (tirzepatida) (Bs 350). ¿Me dan más información para agendar?");
        assertThat(tirse.whatsapp()).startsWith("https://wa.me/59175013150?text=Hola%2C%20vi%20en%20la%20p%C3%A1gina%20web");
        assertThat(vista.porId("pack-reductor").mensajeLoQuiero()).endsWith("¿Cuánto cuesta y cómo agendo?");
        assertThat(WhatsApp.enlace("a b/¿")).isEqualTo("https://wa.me/59175013150?text=a%20b/%C2%BF");
    }

    @Test
    @DisplayName("WEB-RF-05 · si una promo se apaga, sale de la portada y pierde la cinta")
    void promoApagada() {
        List<CatalogoArchivo.Grupo> grupos = new ArrayList<>();
        for (CatalogoArchivo.Grupo g : archivo.grupos()) {
            grupos.add(new CatalogoArchivo.Grupo(g.id(), g.pilar(), g.titulo(), g.bajada(), g.tratamientos().stream()
                    .map(t -> !t.id().equals("tirse") ? t : new CatalogoArchivo.Tratamiento(t.id(), t.nombre(), t.corto(),
                            t.texto(), t.puntos(), t.precio(), t.nota(), t.sedes(), false, null, null, t.orden()))
                    .toList()));
        }
        CatalogoVista sinTirse = ArmadorCatalogo.armar(archivo.conGrupos(grupos));
        assertThat(vista.promos()).extracting(p -> p.tratamiento().id()).containsExactly("tirse", "piso-pelvico");
        assertThat(sinTirse.promos()).extracting(p -> p.tratamiento().id()).containsExactly("piso-pelvico");
        assertThat(sinTirse.porId("tirse").cinta()).isNull();
    }

    @Test
    @DisplayName("WEB-RF-06 · el texto del bot marca promociones y destacados con precio, nota y sede")
    void textoBot() {
        String texto = TextoBot.generar(vista);
        assertThat(texto).startsWith("Catálogo de la página web sentirse-unica.com");
        assertThat(texto).contains("- Tirse (tirzepatida) [PROMOCIÓN]: Bs 350. Promoción vigente.");
        assertThat(texto).contains("- Aplicación de bótox [DESTACADO]: Bs 2.100.");
        assertThat(texto).contains("- Pack reductor: según valoración.");
        assertThat(texto.lines().filter(l -> l.startsWith("- ")).count()).isEqualTo(37);
    }

    @Test
    void preciosEscritosAMano() {
        assertThat(Precios.monto("Bs 2.100")).isEqualTo(2100);
        assertThat(Precios.monto(null)).isZero();
        assertThat(Precios.notaCorta("Por sesión. Tu primera visita…")).isEqualTo("Por sesión");
        assertThat(Precios.notaCorta(null)).isEqualTo("precio de referencia");
    }
}
