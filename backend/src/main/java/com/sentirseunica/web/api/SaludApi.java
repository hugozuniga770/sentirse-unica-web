package com.sentirseunica.web.api;

import com.sentirseunica.web.servicio.CatalogoServicio;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.view.RedirectView;

import java.util.Map;

/** Chequeo de salud para Render y portada de la API. */
@RestController
public class SaludApi {

    private final CatalogoServicio catalogo;
    private final String version;

    public SaludApi(CatalogoServicio catalogo, @Value("${sentirse.version:1.0.0}") String version) {
        this.catalogo = catalogo;
        this.version = version;
    }

    @GetMapping("/api/salud")
    public Map<String, Object> salud() {
        return Map.of("estado", "ok", "version", version, "tratamientos", catalogo.vista().todos().size());
    }

    /** Quien abra la raíz de la API llega a la web. */
    @GetMapping("/")
    public RedirectView raiz() {
        return new RedirectView("https://sentirse-unica.com/");
    }
}
