package com.sentirseunica.web.catalogo;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * El catálogo ya ordenado y listo para mostrarse: lo usan igual las plantillas del sitio,
 * la API pública y el texto que lee el bot.
 */
public record CatalogoVista(List<GrupoVista> grupos, List<PromoVista> promos,
                            Map<String, CatalogoArchivo.Video> videos, Map<String, CatalogoArchivo.Pilar> pilares) {

    public static final String PROMO = "Promo";
    public static final String DESTACADO = "Destacado";

    /** Promociones primero; después, de mayor a menor precio. */
    public static final Comparator<TratamientoVista> ORDEN = Comparator
            .comparingInt((TratamientoVista t) -> PROMO.equals(t.cinta()) ? 0 : 1)
            .thenComparing(Comparator.comparingLong(TratamientoVista::monto).reversed())
            .thenComparingInt(TratamientoVista::orden);

    /** Tarjeta de promoción de la portada, unida a su tratamiento (precio y enlace salen de ahí). */
    public record PromoVista(String etiqueta, String titulo, String subtitulo, List<String> incluye, String nota,
                             TratamientoVista tratamiento) {
    }

    public record GrupoVista(String id, String pilar, String titulo, String bajada, List<TratamientoVista> tratamientos) {
    }

    public record TratamientoVista(String id, String grupoId, String grupo, String pilar, String nombre, String corto,
                                   String texto, List<String> puntos, String precio, String nota, String notaCorta,
                                   String sedes, String cinta, long monto, int orden, String whatsapp) {

        public boolean tienePrecio() {
            return precio != null && !precio.isBlank();
        }

        /** Texto que se abre en WhatsApp con el botón «Lo quiero». */
        public String mensajeLoQuiero() {
            return WhatsApp.mensajeLoQuiero(nombre, precio);
        }

        public boolean esPromo() {
            return PROMO.equals(cinta);
        }

        /** Nota para el detalle: si no hay precio, se explica que se cotiza en la valoración. */
        public String notaDetalle() {
            if (nota != null && !nota.isBlank()) {
                return nota;
            }
            return tienePrecio() ? "" : "Se cotiza en tu valoración.";
        }
    }

    public List<GrupoVista> dePilar(String pilar) {
        return grupos.stream().filter(g -> g.pilar().equals(pilar)).toList();
    }

    public List<TratamientoVista> todos() {
        return grupos.stream().flatMap(g -> g.tratamientos().stream()).toList();
    }

    /** Las promociones y los destacados, para la vitrina de «Todos los tratamientos». */
    public List<TratamientoVista> vitrina() {
        return todos().stream().filter(t -> t.cinta() != null).sorted(ORDEN).toList();
    }

    public TratamientoVista porId(String id) {
        return todos().stream().filter(t -> t.id().equals(id)).findFirst().orElse(null);
    }

    /** Datos que van incrustados en cada página para el detalle y «Mi reserva» (mismo formato que lee sitio.js). */
    public Map<String, Map<String, Object>> datosPagina() {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (TratamientoVista t : todos()) {
            Map<String, Object> d = new LinkedHashMap<>();
            d.put("nombre", t.nombre());
            d.put("grupo", t.grupo());
            d.put("texto", t.texto());
            d.put("puntos", t.puntos());
            d.put("precio", t.precio());
            d.put("nota", t.notaDetalle());
            d.put("sedes", t.sedes());
            d.put("wa", t.whatsapp());
            CatalogoArchivo.Video v = videos.get(t.id());
            if (v != null) {
                Map<String, Object> video = new LinkedHashMap<>();  // con orden fijo: web/ tiene que salir igual cada vez
                video.put("tiktok", v.tiktok());
                video.put("boton", v.boton());
                video.put("duracion", v.duracion());
                d.put("video", video);
            }
            out.put(t.id(), d);
        }
        return out;
    }
}
