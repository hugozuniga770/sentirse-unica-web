package com.sentirseunica.web.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

/**
 * Seguridad:
 * <ul>
 *   <li>{@code /api/**} es público (lo consume la web desde otro dominio) y no usa CSRF.</li>
 *   <li>{@code /panel/**} pide usuario y contraseña. Las credenciales salen de las variables de entorno
 *       {@code ADMIN_USER} y {@code ADMIN_PASSWORD}; nunca están en el repositorio.</li>
 *   <li>Tras 5 intentos fallidos (por IP o por usuario) el panel no acepta otro intento por 15 minutos
 *       ({@link IntentosDeEntrada}).</li>
 *   <li>CORS solo para sentirse-unica.com, www, el dominio de Cloudflare Pages y localhost.</li>
 * </ul>
 */
@Configuration
public class SeguridadConfig {

    private static final Logger LOG = LoggerFactory.getLogger(SeguridadConfig.class);

    @Bean
    SecurityFilterChain cadena(HttpSecurity http, IntentosDeEntrada intentos) throws Exception {
        http
                .addFilterBefore(intentos, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/", "/api/**", "/error", "/panel/panel.css", "/panel/entrar").permitAll()
                        .requestMatchers("/panel/**").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .csrf(c -> c.ignoringRequestMatchers("/api/**"))
                .cors(Customizer.withDefaults())
                .formLogin(f -> f.loginPage("/panel/entrar").defaultSuccessUrl("/panel", true).permitAll())
                .logout(l -> l.logoutUrl("/panel/salir").logoutSuccessUrl("/panel/entrar?salio"))
                .headers(h -> h
                        .contentSecurityPolicy(c -> c.policyDirectives(
                                "default-src 'self'; img-src 'self' data:; style-src 'self' https://fonts.googleapis.com; "
                                        + "font-src https://fonts.gstatic.com; frame-ancestors 'none'; form-action 'self'"))
                        .referrerPolicy(r -> r.policy(
                                org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy.SAME_ORIGIN)));
        return http.build();
    }

    /** El filtro de intentos corre solo dentro de la cadena de seguridad, no como filtro suelto del servidor. */
    @Bean
    FilterRegistrationBean<IntentosDeEntrada> noRegistrarIntentosSuelto(IntentosDeEntrada intentos) {
        FilterRegistrationBean<IntentosDeEntrada> registro = new FilterRegistrationBean<>(intentos);
        registro.setEnabled(false);
        return registro;
    }

    @Bean
    PasswordEncoder codificador() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService usuarios(@Value("${ADMIN_USER:doctora}") String usuario,
                                @Value("${ADMIN_PASSWORD:}") String clave,
                                PasswordEncoder codificador) {
        if (clave.isBlank()) {
            LOG.warn("ADMIN_PASSWORD no está configurada: el panel queda cerrado hasta que la definas en Render.");
            return new InMemoryUserDetailsManager();
        }
        if (clave.length() < 10) {
            LOG.warn("ADMIN_PASSWORD es muy corta; usa al menos 10 caracteres.");
        }
        return new InMemoryUserDetailsManager(User.withUsername(usuario).password(codificador.encode(clave)).roles("ADMIN").build());
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource(@Value("${sentirse.cors}") String origenes) {
        CorsConfiguration c = new CorsConfiguration();
        c.setAllowedOriginPatterns(Arrays.stream(origenes.split(",")).map(String::strip).filter(s -> !s.isEmpty()).toList());
        c.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        c.setAllowedHeaders(List.of("Content-Type"));
        c.setMaxAge(Duration.ofHours(12));
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", c);
        return fuente;
    }
}
