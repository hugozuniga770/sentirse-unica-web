package com.sentirseunica.web.servicio;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Lo que manda {@code sitio.js} cuando alguien envía «Mi reserva» o el formulario de cita.
 *
 * @param tratamientos ids del catálogo (los desconocidos se ignoran)
 * @param interes      opción elegida en el formulario «¿Qué te interesa?»
 * @param origen       {@code carrito} o {@code formulario}
 */
public record SolicitudReserva(
        @NotBlank(message = "Falta el nombre") @Size(max = 120) String nombre,
        @Size(max = 60) String sede,
        @Size(max = 120) String dia,
        @Size(max = 1000) String mensaje,
        @Size(max = 120) String interes,
        @Size(max = 30) List<@Size(max = 60) String> tratamientos,
        @Size(max = 20) String origen) {
}
