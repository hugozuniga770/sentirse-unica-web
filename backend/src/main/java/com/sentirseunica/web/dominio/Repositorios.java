package com.sentirseunica.web.dominio;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Repositorios JPA, juntos porque son pequeños. */
public final class Repositorios {

    private Repositorios() {
    }

    public interface GrupoRepositorio extends JpaRepository<Grupo, String> {
        List<Grupo> findAllByOrderByOrdenAsc();
    }

    public interface TratamientoRepositorio extends JpaRepository<Tratamiento, String> {
        List<Tratamiento> findAllByOrderByOrdenAsc();
    }

    public interface ReservaRepositorio extends JpaRepository<Reserva, Long> {
        List<Reserva> findAllByOrderByCreadaDesc(Pageable pagina);

        long countByEstado(Reserva.Estado estado);
    }
}
