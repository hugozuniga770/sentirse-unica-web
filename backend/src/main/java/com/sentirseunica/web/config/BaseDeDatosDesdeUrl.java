package com.sentirseunica.web.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Neon y Render entregan la base como {@code postgresql://usuario:clave@host/base?sslmode=require}.
 * Spring necesita {@code jdbc:postgresql://host/base?...} con usuario y clave aparte: esta clase
 * hace la traducción a partir de {@code DATABASE_URL}. Sin esa variable se usa H2 en memoria.
 */
public class BaseDeDatosDesdeUrl implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment entorno, SpringApplication aplicacion) {
        String url = entorno.getProperty("DATABASE_URL");
        Map<String, Object> props = traducir(url);
        if (!props.isEmpty()) {
            entorno.getPropertySources().addFirst(new MapPropertySource("databaseUrl", props));
        }
    }

    public static Map<String, Object> traducir(String url) {
        Map<String, Object> props = new HashMap<>();
        if (url == null || url.isBlank()) {
            return props;
        }
        if (url.startsWith("jdbc:")) {
            props.put("spring.datasource.url", url);
            return props;
        }
        if (!url.startsWith("postgres://") && !url.startsWith("postgresql://")) {
            return props;
        }
        URI uri = URI.create(url.replaceFirst("^postgres(ql)?://", "http://"));
        StringBuilder jdbc = new StringBuilder("jdbc:postgresql://").append(uri.getHost());
        if (uri.getPort() > 0) {
            jdbc.append(':').append(uri.getPort());
        }
        jdbc.append(uri.getRawPath());
        String consulta = uri.getRawQuery();
        if (consulta == null || !consulta.contains("sslmode")) {
            consulta = (consulta == null ? "" : consulta + "&") + "sslmode=require";
        }
        jdbc.append('?').append(consulta.replace("&channel_binding=require", "").replace("channel_binding=require&", ""));
        props.put("spring.datasource.url", jdbc.toString());
        String info = uri.getRawUserInfo();
        if (info != null) {
            String[] partes = info.split(":", 2);
            props.put("spring.datasource.username", URLDecoder.decode(partes[0], StandardCharsets.UTF_8));
            if (partes.length > 1) {
                props.put("spring.datasource.password", URLDecoder.decode(partes[1], StandardCharsets.UTF_8));
            }
        }
        props.put("spring.datasource.driver-class-name", "org.postgresql.Driver");
        return props;
    }
}
