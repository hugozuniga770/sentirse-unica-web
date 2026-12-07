package com.sentirseunica.web.catalogo;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Lee y escribe {@code catalogo.json}. */
public final class LectorCatalogo {

    public static final String RECURSO = "catalogo.json";
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private LectorCatalogo() {
    }

    /** El catálogo empaquetado dentro del jar (src/main/resources/catalogo.json). */
    public static CatalogoArchivo delClasspath() {
        try (InputStream in = LectorCatalogo.class.getClassLoader().getResourceAsStream(RECURSO)) {
            if (in == null) {
                throw new IllegalStateException("No se encontró " + RECURSO + " en el classpath");
            }
            return JSON.readValue(in, CatalogoArchivo.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static CatalogoArchivo de(Path archivo) {
        try {
            return JSON.readValue(Files.readAllBytes(archivo), CatalogoArchivo.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String aJson(CatalogoArchivo catalogo) {
        try {
            return JSON.writeValueAsString(catalogo) + "\n";
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static String aJsonCompacto(Object valor) {
        try {
            return new ObjectMapper().writeValueAsString(valor);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
