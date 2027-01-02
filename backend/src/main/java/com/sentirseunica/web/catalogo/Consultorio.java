package com.sentirseunica.web.catalogo;

import com.sentirseunica.web.catalogo.CatalogoVista.GrupoVista;
import com.sentirseunica.web.catalogo.CatalogoVista.PromoVista;
import com.sentirseunica.web.catalogo.CatalogoVista.TratamientoVista;

import java.util.List;
import java.util.Locale;

/**
 * Un consultorio donde atiende la doctora. Es la única fuente de direcciones, horarios y precio de la
 * consulta: la usan la página «Consultorios», la portada, «La clínica» y el pie.
 *
 * <p>Qué tratamientos hay en cada uno sale del campo {@code sedes} del catálogo, así que si la doctora lo
 * edita en el panel y se exporta el catálogo, la página cambia sola.</p>
 *
 * @param id       ancla de la página y clase CSS
 * @param clave    texto que se busca en {@code sedes}, en minúsculas
 * @param color    variante de color de la tarjeta ({@code null} = naranja)
 * @param lugar    dirección o, si no la tenemos, el nombre del lugar
 * @param llegada  qué hacer al llegar
 * @param horario  días y horas en una frase
 * @param turnos   lo mismo para «¿Dónde está la doctora?»: días (0 domingo … 6 sábado) y horas, por ejemplo
 *                 {@code "1,3,5 10:30-12:00"}; {@code null} si no sabemos los días
 * @param video    video de la doctora que muestra el camino, o {@code null}
 * @param promoPropia promoción del consultorio que no depende de un tratamiento, o {@code null}
 * @param consulta precio de la consulta
 */
public record Consultorio(String id, String clave, String nombre, String color, String resumen, String lugar,
                          String llegada, String horario, String turnos, String mapa, String video, String consulta, String notaConsulta,
                          String promoPropia) {

    /**
     * Lo que la gente busca, con sus palabras, y el grupo del catálogo que lo resuelve ({@code null} = no sabe).
     * Con {@code tratamiento}, solo salen los consultorios que hacen ese tratamiento.
     */
    public record Motivo(String grupo, String tratamiento, String texto, String pedido) {
    }

    public static final List<Motivo> MOTIVOS = List.of(
            new Motivo("piso-pelvico", "piso-pelvico", "Escapes de orina o piso pélvico", "Piso pélvico"),
            new Motivo("peso", null, "Bajar de peso", "Control de peso (Tirse)"),
            new Motivo("facial", null, "Rostro y arrugas", "Estética facial"),
            new Motivo("corporal", null, "Grasa y flacidez", "Estética corporal"),
            new Motivo("rehabilitacion", null, "Dolor o una lesión", "Fisioterapia y rehabilitación"),
            new Motivo("piso-pelvico", "laser-vaginal", "Sequedad íntima o láser", "Láser vaginal"),
            new Motivo(null, null, "No sé, quiero una consulta", "Una consulta con la doctora"));

    /** En el orden en que se muestran. */
    public static final List<Consultorio> TODOS = List.of(
            new Consultorio("top-center", "top center", "Top Center", null,
                    "El consultorio principal: fisioterapia, piso pélvico, estética y control de peso.",
                    "Av. Beni #142, entre 1er y 2do anillo. Edificio Top Center, piso 13, oficina B",
                    "Sube al piso 13. El consultorio es casi el último, de color naranja.",
                    "Lunes a viernes de 18:30 a 22:00; sábado y domingo, a pedido", "1,2,3,4,5 18:30-22:00",
                    "https://maps.app.goo.gl/F8XwXMzSdWx75d3q7", "https://www.tiktok.com/@sentirseunica/video/7680283687312821524",
                    "Bs 250", "No se cobra si realizas el tratamiento.", null),
            new Consultorio("incor", "incor", "Clínica INCOR", "oro",
                    "Piso pélvico por la mañana. No pagas la consulta si te haces el tratamiento.",
                    "Clínica INCOR, Centro de la Mujer",
                    "Ve al Centro de la Mujer y pregunta por la Dra. Giovanna Daza.",
                    "Lunes, miércoles y viernes de 10:30 a 12:00", "1,3,5 10:30-12:00",
                    "https://maps.app.goo.gl/4UD5dZ7rjZDpFFFZ8", null,
                    "Bs 250", "No se cobra si realizas el tratamiento.",
                    "No pagas la consulta si te haces el tratamiento"),
            new Consultorio("cies", "cies", "CIES Regional", "cafe",
                    "Consultas y láser vaginal a primera hora.",
                    "CIES Regional, piso 3, consultorio 315",
                    "Saca tu ficha en ventanilla y ve al consultorio 315, en el piso 3.",
                    "Lunes, miércoles y viernes de 08:00 a 10:00", "1,3,5 08:00-10:00",
                    "https://maps.app.goo.gl/ho6TheHHByWx1rhr6", null,
                    "Bs 180", "Incluye una muestra médica.", null));

    public boolean atiende(TratamientoVista t) {
        return t.sedes() != null && t.sedes().toLowerCase(Locale.ROOT).contains(clave);
    }

    /** Las promociones vigentes que se pueden hacer aquí. */
    public List<PromoVista> promos(CatalogoVista catalogo) {
        return catalogo.promos().stream().filter(p -> atiende(p.tratamiento())).toList();
    }

    /** Los grupos del catálogo solo con lo que se hace aquí; los que quedan vacíos no aparecen. */
    public List<GrupoVista> grupos(CatalogoVista catalogo) {
        return catalogo.grupos().stream()
                .map(g -> new GrupoVista(g.id(), g.pilar(), g.titulo(), g.bajada(),
                        g.tratamientos().stream().filter(this::atiende).toList()))
                .filter(g -> !g.tratamientos().isEmpty())
                .toList();
    }

    /** «Lo quiero» con el consultorio ya elegido, para que el bot no tenga que preguntarlo. */
    public String loQuiero(TratamientoVista t) {
        return WhatsApp.enlace(WhatsApp.mensajeLoQuiero(t.nombre() + " en " + nombre, t.precio()));
    }

    /** Si aquí se atiende ese motivo. */
    public boolean atiendeMotivo(CatalogoVista catalogo, Motivo m) {
        return m.grupo() == null || grupos(catalogo).stream().filter(g -> g.id().equals(m.grupo()))
                .flatMap(g -> g.tratamientos().stream())
                .anyMatch(t -> m.tratamiento() == null || m.tratamiento().equals(t.id()));
    }

    /** La promoción de ese grupo que se puede hacer aquí, o {@code null}. */
    public PromoVista promoDe(CatalogoVista catalogo, String grupoId) {
        return promos(catalogo).stream().filter(p -> p.tratamiento().grupoId().equals(grupoId)).findFirst().orElse(null);
    }

    /** Mensaje del buscador «¿Qué te pasa?»: el motivo y el consultorio ya elegidos. */
    public String quiero(String motivo) {
        return WhatsApp.enlace("Hola, vi en la página web y quiero: " + motivo + " en " + nombre + ". ¿Qué horarios tienen?");
    }

    public String agendar() {
        return WhatsApp.enlace("Hola, vi en la página web y quiero una consulta en " + nombre + ". ¿Qué horarios tienen?");
    }

    /** Lo que no tiene ninguno de los tres consultorios en el catálogo (por ejemplo, a domicilio). */
    public static List<TratamientoVista> sinConsultorio(CatalogoVista catalogo) {
        return catalogo.todos().stream().filter(t -> TODOS.stream().noneMatch(c -> c.atiende(t))).toList();
    }
}
