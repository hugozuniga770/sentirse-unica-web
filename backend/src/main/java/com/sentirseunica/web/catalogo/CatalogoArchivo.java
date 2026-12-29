package com.sentirseunica.web.catalogo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Map;

/**
 * Forma exacta de {@code catalogo.json}: la fuente de verdad versionada en Git.
 *
 * <p>El panel puede editar el catálogo en la base de datos y exportarlo otra vez en este mismo
 * formato, así el archivo del repositorio, la API y el sitio estático nunca se separan.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CatalogoArchivo(int version, List<Grupo> grupos, List<Video> videos, List<Portada> portada,
                              Map<String, Pilar> pilares) {

    /** Copia con otros grupos (lo usa el panel al exportar lo editado en la base de datos). */
    public CatalogoArchivo conGrupos(List<Grupo> nuevos) {
        return new CatalogoArchivo(version, nuevos, videos, portada, pilares);
    }

    /**
     * Video de TikTok de la doctora que se despliega en un tratamiento (puede haber varios por tratamiento). Va aparte de los tratamientos
     * para que no se pierda al exportar el catálogo desde el panel.
     *
     * @param tiktok número del video (lo que va después de {@code /video/} en su enlace)
     * @param boton  texto del botón, por ejemplo «La doctora te explica»
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Video(String tratamiento, String tiktok, String boton, String duracion) {
    }

    /**
     * Tarjeta grande de la portada para una promoción. Solo se muestra mientras el tratamiento
     * siga visible y marcado como promoción.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Portada(String tratamiento, String etiqueta, String titulo, String subtitulo, List<String> incluye,
                          String nota) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Grupo(String id, String pilar, String titulo, String bajada, List<Tratamiento> tratamientos) {
    }

    /**
     * Un tratamiento tal como lo escribe la doctora.
     *
     * @param precio    texto libre ("Bs 2.100"); {@code null} significa «según valoración»
     * @param promocion aparece primero y con la cinta «Promo»
     * @param destacado fuerza la cinta «Destacado» (también se pone sola desde Bs 2.000)
     * @param visible   {@code false} lo oculta de la web sin borrarlo
     * @param orden     desempate estable cuando dos tratamientos valen lo mismo
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Tratamiento(String id, String nombre, String corto, String texto, List<String> puntos,
                              String precio, String nota, String sedes, Boolean promocion, Boolean destacado,
                              Boolean visible, Integer orden) {

        public boolean esPromocion() {
            return Boolean.TRUE.equals(promocion);
        }

        public boolean esDestacado() {
            return Boolean.TRUE.equals(destacado);
        }

        public boolean esVisible() {
            return visible == null || visible;
        }

        public int ordenONueve() {
            return orden == null ? 999 : orden;
        }
    }

    /** Página de cada pilar (fisioterapia, faciales, corporales). {@code h1} admite un {@code <span class="script">}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Pilar(String archivo, String titulo, String menu, String foto, String h1, String bajada,
                        String descripcion) {
    }
}
