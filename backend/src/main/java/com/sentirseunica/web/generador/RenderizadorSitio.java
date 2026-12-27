package com.sentirseunica.web.generador;

import com.sentirseunica.web.catalogo.CatalogoArchivo;
import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.catalogo.Consultorio;
import com.sentirseunica.web.catalogo.LectorCatalogo;
import com.sentirseunica.web.catalogo.WhatsApp;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.time.Year;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Convierte el catálogo en las páginas HTML de sentirse-unica.com con las plantillas
 * {@code templates/sitio/*.html}. No necesita Spring levantado ni base de datos.
 */
public class RenderizadorSitio {

    public static final String DOMINIO = "https://sentirse-unica.com/";

    /** Menú principal, en orden. */
    public static final List<Enlace> NAV = List.of(
            new Enlace("index.html", "Inicio"),
            new Enlace("consultorios.html", "Consultorios"),
            new Enlace("fisioterapia.html", "Fisioterapia"),
            new Enlace("faciales.html", "Faciales"),
            new Enlace("corporales.html", "Corporales"),
            new Enlace("tratamientos.html", "Todos los tratamientos"),
            new Enlace("clinica.html", "La clínica"));

    /** Ancho y alto de cada foto de la doctora (evita saltos al cargar). */
    public static final Map<String, int[]> FOTOS = Map.of(
            "doctora-consultorio", new int[]{1100, 1250},
            "doctora-estetica", new int[]{1000, 1094},
            "doctora-sonrie", new int[]{1000, 1066},
            "doctora-retrato", new int[]{800, 846});

    /** Al final de cada página de pilar se invita a ver otro pilar. */
    private static final Map<String, Enlace> OTRO_PILAR = Map.of(
            "fisioterapia", new Enlace("faciales.html", "Ver estética facial"),
            "faciales", new Enlace("corporales.html", "Ver estética corporal"),
            "corporales", new Enlace("faciales.html", "Ver estética facial"));

    public static final String REDIRECCIONES = """
            /menu        /                     301
            /menu.html   /                     301
            /topcenter   /consultorios.html#top-center 302
            /incor       /consultorios.html#incor 302
            /cies        /consultorios.html#cies 302
            /blog        /clinica.html#preguntas 301
            /blog.html   /clinica.html#preguntas 301
            """;

    /** Cabeceras para Cloudflare Pages (formato de archivo {@code _headers}). */
    public static final String CABECERAS = """
            /*
              X-Content-Type-Options: nosniff
              Referrer-Policy: strict-origin-when-cross-origin
              X-Frame-Options: SAMEORIGIN
              Permissions-Policy: camera=(), microphone=(), geolocation=()

            /img/*
              Cache-Control: public, max-age=2592000

            /css/*
              Cache-Control: public, max-age=86400

            /js/*
              Cache-Control: public, max-age=86400

            /catalogo-bot.txt
              Content-Type: text/plain; charset=utf-8
              X-Robots-Tag: noindex
            """;

    public record Enlace(String archivo, String nombre) {
        public String texto() {
            return nombre;
        }
    }

    public record Pagina(String titulo, String descripcion, String archivo) {
        public String url() {
            // Cloudflare Pages sirve /clinica y redirige /clinica.html (308): la canónica va sin .html
            return DOMINIO + ("index.html".equals(archivo) ? "" : archivo.replaceFirst("\\.html$", ""));
        }
    }

    /** Ayudante disponible en las plantillas como {@code ${enlaces.wa('texto')}}. */
    public static final class Enlaces {
        public String wa(String texto) {
            return WhatsApp.enlace(texto);
        }
    }

    private final SpringTemplateEngine motor;
    private final String api;
    private final int anio;

    /**
     * @param api  URL pública de la API (por ejemplo {@code https://api.sentirse-unica.com}); vacía si todavía no
     *             existe: la web funciona igual, solo no sincroniza precios ni guarda reservas
     * @param anio año del pie de página
     */
    public RenderizadorSitio(String api, int anio) {
        this.api = api == null ? "" : api.strip().replaceAll("/+$", "");
        this.anio = anio;
        ClassLoaderTemplateResolver resolutor = new ClassLoaderTemplateResolver();
        resolutor.setPrefix("templates/");
        resolutor.setSuffix(".html");
        resolutor.setTemplateMode(TemplateMode.HTML);
        resolutor.setCharacterEncoding("UTF-8");
        resolutor.setCacheable(false);
        this.motor = new SpringTemplateEngine();
        this.motor.setTemplateResolver(resolutor);
    }

    public RenderizadorSitio(String api) {
        this(api, Year.now().getValue());
    }

    /** Todas las páginas: nombre de archivo → HTML. */
    public Map<String, String> paginas(CatalogoVista catalogo) {
        String datosJson = LectorCatalogo.aJsonCompacto(catalogo.datosPagina()).replace("</", "<\\/");
        Map<String, String> out = new LinkedHashMap<>();

        out.put("index.html", render("sitio/inicio", catalogo, datosJson, new Pagina(
                "Sentirse Única · Dra. Giovanna Daza | Fisioterapia, piso pélvico y estética en Santa Cruz",
                descripcionInicio(catalogo), "index.html"), Map.of("promos", catalogo.promos())));

        for (Map.Entry<String, CatalogoArchivo.Pilar> e : catalogo.pilares().entrySet()) {
            CatalogoArchivo.Pilar p = e.getValue();
            out.put(p.archivo(), render("sitio/pilar", catalogo, datosJson,
                    new Pagina(p.titulo() + " | Sentirse Única · Santa Cruz", p.descripcion(), p.archivo()),
                    Map.of("pilar", p, "grupos", catalogo.dePilar(e.getKey()), "otro", OTRO_PILAR.get(e.getKey()))));
        }

        out.put("consultorios.html", render("sitio/consultorios", catalogo, datosJson, new Pagina(
                "Consultorios en Santa Cruz: Top Center, INCOR y CIES | Sentirse Única",
                "Dónde atiende la Dra. Giovanna Daza en Santa Cruz: direcciones, horarios, tratamientos y promociones en Top Center, Clínica INCOR y CIES Regional.",
                "consultorios.html"), Map.of("sinConsultorio", Consultorio.sinConsultorio(catalogo), "motivos", Consultorio.MOTIVOS)));

        out.put("tratamientos.html", render("sitio/tratamientos", catalogo, datosJson, new Pagina(
                "Todos los tratamientos y precios | Sentirse Única",
                "Menú completo de tratamientos de Sentirse Única en Santa Cruz: fisioterapia, piso pélvico, estética facial y corporal, con precios.",
                "tratamientos.html"), Map.of()));

        out.put("clinica.html", render("sitio/clinica", catalogo, datosJson, new Pagina(
                "La clínica y la Dra. Giovanna Daza | Sentirse Única",
                "Conoce a la Dra. Giovanna Daza y las sedes de Sentirse Única en Santa Cruz: Top Center, Clínica INCOR y CIES Regional.",
                "clinica.html"), Map.of()));
        return out;
    }

    /** La descripción para Google nombra las promociones vigentes con su precio. */
    static String descripcionInicio(CatalogoVista catalogo) {
        StringBuilder promos = new StringBuilder();
        for (CatalogoVista.PromoVista p : catalogo.promos()) {
            if (!promos.isEmpty()) {
                promos.append(" y ");
            }
            String nombre = p.tratamiento().nombre().replaceAll("\\s*\\(.*\\)", "");
            promos.append(nombre.toLowerCase(Locale.ROOT).equals("piso pélvico") ? "piso pélvico" : nombre)
                    .append(" a ").append(p.tratamiento().precio());
        }
        String inicio = promos.isEmpty() ? "Sentirse Única en Santa Cruz." : "Promociones de Sentirse Única en Santa Cruz: " + promos + ".";
        return inicio + " Fisioterapia y medicina estética con la Dra. Giovanna Daza. Agenda por WhatsApp al 750 131 50.";
    }

    private String render(String plantilla, CatalogoVista catalogo, String datosJson, Pagina pagina, Map<String, Object> extra) {
        Context ctx = new Context(Locale.forLanguageTag("es-BO"));
        ctx.setVariable("pagina", pagina);
        ctx.setVariable("catalogo", catalogo);
        ctx.setVariable("datosJson", datosJson);
        ctx.setVariable("nav", NAV);
        ctx.setVariable("consultorios", Consultorio.TODOS);
        ctx.setVariable("fotos", FOTOS);
        ctx.setVariable("enlaces", new Enlaces());
        ctx.setVariable("api", api);
        ctx.setVariable("anio", anio);
        extra.forEach(ctx::setVariable);
        return motor.process(plantilla, ctx);
    }
}
