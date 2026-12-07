package com.sentirseunica.web.generador;

import com.sentirseunica.web.catalogo.ArmadorCatalogo;
import com.sentirseunica.web.catalogo.CatalogoArchivo;
import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.catalogo.LectorCatalogo;
import com.sentirseunica.web.catalogo.TextoBot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Regenera el sitio estático que publica Cloudflare Pages.
 *
 * <pre>
 *   cd backend
 *   mvn -q compile exec:java                 # escribe en ../web
 *   mvn -q compile exec:java -Dexec.args="../web ../catalogo-editado.json"
 * </pre>
 *
 * <p>Variables opcionales: {@code SENTIRSE_API} (URL pública de la API, se incrusta en una
 * etiqueta {@code <meta>}) y {@code SENTIRSE_ANIO} (año del pie, para que el resultado sea
 * reproducible en CI).</p>
 */
public final class GeneradorSitio {

    private GeneradorSitio() {
    }

    public static void main(String[] args) throws IOException {
        Path salida = Path.of(args.length > 0 ? args[0] : "../web").toAbsolutePath().normalize();
        CatalogoArchivo archivo = args.length > 1 ? LectorCatalogo.de(Path.of(args[1])) : LectorCatalogo.delClasspath();
        String api = System.getenv().getOrDefault("SENTIRSE_API", leerApiActual(salida));
        String anio = System.getenv("SENTIRSE_ANIO");

        RenderizadorSitio renderizador = anio == null ? new RenderizadorSitio(api) : new RenderizadorSitio(api, Integer.parseInt(anio));
        CatalogoVista catalogo = ArmadorCatalogo.armar(archivo);
        Map<String, String> paginas = renderizador.paginas(catalogo);

        Files.createDirectories(salida);
        for (Map.Entry<String, String> p : paginas.entrySet()) {
            Files.writeString(salida.resolve(p.getKey()), p.getValue(), StandardCharsets.UTF_8);
        }
        Files.writeString(salida.resolve("_redirects"), RenderizadorSitio.REDIRECCIONES, StandardCharsets.UTF_8);
        Files.writeString(salida.resolve("_headers"), RenderizadorSitio.CABECERAS, StandardCharsets.UTF_8);
        Files.writeString(salida.resolve("catalogo-bot.txt"), TextoBot.generar(catalogo), StandardCharsets.UTF_8);

        System.out.printf("Sitio generado en %s: %d tratamientos, páginas %s%n",
                salida, catalogo.todos().size(), paginas.keySet());
    }

    /** Conserva la URL de la API que ya estaba publicada si no se pasa {@code SENTIRSE_API}. */
    static String leerApiActual(Path salida) {
        try {
            String html = Files.readString(salida.resolve("index.html"));
            var m = java.util.regex.Pattern.compile("<meta name=\"sentirse-api\" content=\"([^\"]*)\"").matcher(html);
            return m.find() ? m.group(1) : "";
        } catch (IOException e) {
            return "";
        }
    }
}
