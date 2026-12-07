package com.sentirseunica.web.api;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Límite simple por IP para el formulario público (ventana deslizante de un minuto, en memoria).
 * Suficiente para una sola instancia en Render; frena a los bots que llenan formularios.
 */
@Component
public class LimiteDePeticiones {

    private static final long VENTANA_MS = 60_000;

    private final int maximoPorMinuto;
    private final Clock reloj;
    private final Map<String, Deque<Long>> marcas = new ConcurrentHashMap<>();

    @Autowired
    public LimiteDePeticiones(@Value("${sentirse.reservas.maximo-por-minuto:6}") int maximoPorMinuto) {
        this(maximoPorMinuto, Clock.systemUTC());
    }

    LimiteDePeticiones(int maximoPorMinuto, Clock reloj) {
        this.maximoPorMinuto = maximoPorMinuto;
        this.reloj = reloj;
    }

    public boolean permitir(String clave) {
        long ahora = reloj.millis();
        if (marcas.size() > 10_000) {
            marcas.clear();
        }
        Deque<Long> cola = marcas.computeIfAbsent(clave, k -> new ArrayDeque<>());
        synchronized (cola) {
            while (!cola.isEmpty() && ahora - cola.peekFirst() > VENTANA_MS) {
                cola.pollFirst();
            }
            if (cola.size() >= maximoPorMinuto) {
                return false;
            }
            cola.addLast(ahora);
            return true;
        }
    }
}
