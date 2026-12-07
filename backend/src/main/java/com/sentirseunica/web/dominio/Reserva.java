package com.sentirseunica.web.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Copia de una reserva que alguien armó en la web. La reserva de verdad sigue llegando por
 * WhatsApp (ahí contesta el bot); esta copia sirve para medir qué tratamientos se piden y
 * no perder a nadie si cierra WhatsApp antes de enviar.
 */
@Entity
@Table(name = "reserva")
public class Reserva {

    public enum Estado { NUEVA, CONTACTADA, CONFIRMADA, DESCARTADA }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 60)
    private String sede;

    @Column(length = 120)
    private String dia;

    /** Tratamientos elegidos, uno por línea ("Tirse (tirzepatida) · Bs 350"). */
    @Column(length = 2000)
    private String detalle;

    @Column(length = 1000)
    private String mensaje;

    /** "carrito" (Mi reserva) o "formulario" (Agenda tu cita). */
    @Column(length = 20)
    private String origen;

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private Estado estado = Estado.NUEVA;

    @Column(nullable = false)
    private Instant creada;

    protected Reserva() {
    }

    public Reserva(String nombre, String sede, String dia, String detalle, String mensaje, String origen) {
        this.nombre = nombre;
        this.sede = sede;
        this.dia = dia;
        this.detalle = detalle;
        this.mensaje = mensaje;
        this.origen = origen;
        this.creada = Instant.now();
    }

    public void cambiarEstado(Estado nuevo) {
        this.estado = nuevo;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getSede() {
        return sede;
    }

    public String getDia() {
        return dia;
    }

    public String getDetalle() {
        return detalle;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String getOrigen() {
        return origen;
    }

    public Estado getEstado() {
        return estado;
    }

    public Instant getCreada() {
        return creada;
    }
}
