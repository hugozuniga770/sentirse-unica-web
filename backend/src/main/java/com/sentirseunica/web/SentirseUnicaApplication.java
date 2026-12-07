package com.sentirseunica.web;

import com.sentirseunica.web.servicio.CatalogoServicio;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * API y panel de Sentirse Única.
 *
 * <ul>
 *   <li>{@code /api/tratamientos}, {@code /api/catalogo}, {@code /api/catalogo-bot.txt}: catálogo público.</li>
 *   <li>{@code POST /api/reservas}: copia de cada reserva armada en la web.</li>
 *   <li>{@code /panel}: editar precios y promociones, ver reservas, exportar el catálogo.</li>
 * </ul>
 */
@SpringBootApplication
@EnableJpaRepositories(considerNestedRepositories = true)
public class SentirseUnicaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SentirseUnicaApplication.class, args);
    }

    /**
     * Al arrancar con la base vacía, copia el catálogo del repositorio. Corre antes de que el
     * servidor web acepte peticiones, así nadie ve un catálogo a medio sembrar.
     */
    @Bean
    SmartInitializingSingleton sembrarCatalogo(CatalogoServicio catalogo) {
        return catalogo::sembrarSiHaceFalta;
    }
}
