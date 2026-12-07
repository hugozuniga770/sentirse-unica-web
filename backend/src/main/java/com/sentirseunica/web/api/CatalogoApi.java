package com.sentirseunica.web.api;

import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.servicio.CatalogoServicio;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Catálogo público: lo leen la web (precios al día) y el bot de WhatsApp. */
@RestController
@RequestMapping("/api")
public class CatalogoApi {

    private static final CacheControl CINCO_MINUTOS = CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic();
    private static final MediaType TEXTO = new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8);

    private final CatalogoServicio catalogo;

    public CatalogoApi(CatalogoServicio catalogo) {
        this.catalogo = catalogo;
    }

    /** Todos los tratamientos visibles, en el orden de la web (promos primero, luego del más caro al más barato). */
    @GetMapping("/tratamientos")
    public ResponseEntity<List<CatalogoVista.TratamientoVista>> tratamientos() {
        return ResponseEntity.ok().cacheControl(CINCO_MINUTOS).body(catalogo.vista().todos());
    }

    @GetMapping("/tratamientos/{id}")
    public ResponseEntity<CatalogoVista.TratamientoVista> tratamiento(@PathVariable String id) {
        CatalogoVista.TratamientoVista t = catalogo.vista().porId(id);
        return t == null ? ResponseEntity.notFound().build() : ResponseEntity.ok().cacheControl(CINCO_MINUTOS).body(t);
    }

    /** Catálogo agrupado, con las promociones de la portada. */
    @GetMapping("/catalogo")
    public ResponseEntity<Map<String, Object>> catalogo() {
        CatalogoVista v = catalogo.vista();
        return ResponseEntity.ok().cacheControl(CINCO_MINUTOS)
                .body(Map.of("grupos", v.grupos(), "promociones", v.promos(), "vitrina", v.vitrina()));
    }

    /** El mismo resumen que el bot tiene en sus instrucciones, generado desde el catálogo vivo. */
    @GetMapping(value = "/catalogo-bot.txt", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<String> textoBot() {
        return ResponseEntity.ok().contentType(TEXTO).cacheControl(CINCO_MINUTOS).body(catalogo.textoBot());
    }
}
