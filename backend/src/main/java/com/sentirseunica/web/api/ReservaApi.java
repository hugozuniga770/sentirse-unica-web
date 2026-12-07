package com.sentirseunica.web.api;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentirseunica.web.dominio.Reserva;
import com.sentirseunica.web.servicio.ReservaServicio;
import com.sentirseunica.web.servicio.SolicitudReserva;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Recibe la copia de cada reserva de la web.
 *
 * <p>{@code sitio.js} la manda con {@code navigator.sendBeacon} como {@code text/plain} (así el
 * navegador no hace la consulta previa de CORS y el envío sobrevive aunque se abra WhatsApp en
 * otra pestaña), por eso se aceptan los dos tipos de contenido.</p>
 */
@RestController
@RequestMapping("/api/reservas")
public class ReservaApi {

    private final ReservaServicio reservas;
    private final ObjectMapper json;
    private final Validator validador;
    private final LimiteDePeticiones limite;

    public ReservaApi(ReservaServicio reservas, ObjectMapper json, Validator validador, LimiteDePeticiones limite) {
        this.reservas = reservas;
        this.json = json;
        this.validador = validador;
        this.limite = limite;
    }

    @PostMapping(consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE})
    public ResponseEntity<Map<String, Object>> crear(@RequestBody String cuerpo, HttpServletRequest peticion) {
        if (!limite.permitir(ipDe(peticion))) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of("error", "Demasiados envíos seguidos; intenta en un minuto."));
        }
        if (cuerpo == null || cuerpo.length() > 8_000) {
            return ResponseEntity.badRequest().body(Map.of("error", "Solicitud demasiado grande."));
        }
        SolicitudReserva solicitud;
        try {
            solicitud = json.readValue(cuerpo, SolicitudReserva.class);
        } catch (JsonProcessingException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "JSON inválido."));
        }
        Set<ConstraintViolation<SolicitudReserva>> errores = validador.validate(solicitud);
        if (!errores.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", errores.stream()
                    .map(ConstraintViolation::getMessage).sorted().collect(Collectors.joining("; "))));
        }
        Reserva r = reservas.registrar(solicitud);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", r.getId(), "estado", r.getEstado().name()));
    }

    /**
     * El proxy de Render agrega la IP real del visitante al final de {@code X-Forwarded-For};
     * se toma la última porque las primeras las puede inventar el cliente.
     */
    static String ipDe(HttpServletRequest peticion) {
        String reenviada = peticion.getHeader("X-Forwarded-For");
        if (reenviada != null && !reenviada.isBlank()) {
            String[] partes = reenviada.split(",");
            return partes[partes.length - 1].strip();
        }
        return peticion.getRemoteAddr();
    }
}
