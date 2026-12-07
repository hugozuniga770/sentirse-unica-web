package com.sentirseunica.web.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bloqueo del inicio de sesión del panel: tras 5 intentos fallidos desde la misma IP, o contra el
 * mismo usuario, no se acepta otro intento por 15 minutos. Un ingreso correcto limpia el contador.
 *
 * <p>Se cuenta por IP (frena a quien prueba contraseñas) y por usuario (frena a quien cambia de IP).
 * La IP es la que deja el proxy de Render ({@code server.forward-headers-strategy: native}).</p>
 */
@Component
public class IntentosDeEntrada extends OncePerRequestFilter {

    private static final Logger LOG = LoggerFactory.getLogger(IntentosDeEntrada.class);

    private record Registro(int fallos, long bloqueadoHasta) {
    }

    private final int maximo;
    private final Duration espera;
    private final Clock reloj;
    private final Map<String, Registro> registros = new ConcurrentHashMap<>();

    @Autowired
    public IntentosDeEntrada(@Value("${sentirse.panel.intentos:5}") int maximo,
                             @Value("${sentirse.panel.espera-minutos:15}") long esperaMinutos) {
        this(maximo, Duration.ofMinutes(esperaMinutos), Clock.systemUTC());
    }

    IntentosDeEntrada(int maximo, Duration espera, Clock reloj) {
        this.maximo = maximo;
        this.espera = espera;
        this.reloj = reloj;
    }

    /** Solo mira el POST del formulario de entrada. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest peticion) {
        String ruta = peticion.getRequestURI().substring(peticion.getContextPath().length());
        return !("POST".equals(peticion.getMethod()) && "/panel/entrar".equals(ruta));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
            throws ServletException, IOException {
        if (bloqueado(claveIp(peticion.getRemoteAddr())) || bloqueado(claveUsuario(peticion.getParameter("username")))) {
            respuesta.sendRedirect(peticion.getContextPath() + "/panel/entrar?bloqueado");
            return;
        }
        cadena.doFilter(peticion, respuesta);
    }

    @EventListener
    public void alFallar(AbstractAuthenticationFailureEvent evento) {
        String ip = ipDe(evento.getAuthentication().getDetails());
        fallo(claveIp(ip));
        fallo(claveUsuario(evento.getAuthentication().getName()));
        LOG.warn("Intento fallido de entrar al panel desde {}", ip);
    }

    @EventListener
    public void alEntrar(AuthenticationSuccessEvent evento) {
        registros.remove(claveIp(ipDe(evento.getAuthentication().getDetails())));
        registros.remove(claveUsuario(evento.getAuthentication().getName()));
    }

    boolean bloqueado(String clave) {
        Registro r = registros.get(clave);
        return r != null && r.bloqueadoHasta() > reloj.millis();
    }

    void fallo(String clave) {
        long ahora = reloj.millis();
        if (registros.size() > 10_000) {
            registros.clear();
        }
        registros.compute(clave, (k, r) -> {
            int fallos = (r == null || (r.bloqueadoHasta() > 0 && r.bloqueadoHasta() <= ahora)) ? 1 : r.fallos() + 1;
            long hasta = fallos >= maximo ? ahora + espera.toMillis() : 0;
            return new Registro(fallos, hasta);
        });
    }

    static String claveIp(String ip) {
        return "ip:" + (ip == null ? "?" : ip);
    }

    static String claveUsuario(String usuario) {
        return "usuario:" + (usuario == null ? "" : usuario.strip().toLowerCase(Locale.ROOT));
    }

    private static String ipDe(Object detalles) {
        return detalles instanceof WebAuthenticationDetails w ? w.getRemoteAddress() : null;
    }
}
