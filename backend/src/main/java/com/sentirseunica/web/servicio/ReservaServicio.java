package com.sentirseunica.web.servicio;

import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.dominio.Repositorios.ReservaRepositorio;
import com.sentirseunica.web.dominio.Reserva;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

/** Guarda la copia de las reservas que llegan desde la web y las lista en el panel. */
@Service
public class ReservaServicio {

    static final Set<String> ORIGENES = Set.of("carrito", "formulario");
    static final int MAX_TRATAMIENTOS = 20;

    private final ReservaRepositorio reservas;
    private final CatalogoServicio catalogo;

    public ReservaServicio(ReservaRepositorio reservas, CatalogoServicio catalogo) {
        this.reservas = reservas;
        this.catalogo = catalogo;
    }

    @Transactional
    public Reserva registrar(SolicitudReserva s) {
        List<String> lineas = new ArrayList<>();
        if (s.tratamientos() != null) {
            CatalogoVista vista = catalogo.vista();
            s.tratamientos().stream().distinct().limit(MAX_TRATAMIENTOS).forEach(id -> {
                CatalogoVista.TratamientoVista t = vista.porId(id);
                if (t != null) {
                    lineas.add(t.nombre() + " · " + (t.tienePrecio() ? t.precio() : "según valoración"));
                }
            });
        }
        if (s.interes() != null && !s.interes().isBlank()) {
            lineas.add("Interés: " + s.interes().strip());
        }
        String origen = s.origen() != null && ORIGENES.contains(s.origen()) ? s.origen() : "carrito";
        return reservas.save(new Reserva(s.nombre().strip(), CatalogoServicio.limpio(s.sede()),
                CatalogoServicio.limpio(s.dia()), String.join("\n", lineas), CatalogoServicio.limpio(s.mensaje()), origen));
    }

    @Transactional(readOnly = true)
    public List<Reserva> recientes(int cuantas) {
        return reservas.findAllByOrderByCreadaDesc(PageRequest.of(0, cuantas));
    }

    @Transactional(readOnly = true)
    public long nuevas() {
        return reservas.countByEstado(Reserva.Estado.NUEVA);
    }

    @Transactional
    public void cambiarEstado(long id, Reserva.Estado estado) {
        Reserva r = reservas.findById(id).orElseThrow(() -> new NoSuchElementException("No existe la reserva " + id));
        r.cambiarEstado(estado);
    }
}
