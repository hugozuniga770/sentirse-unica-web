package com.sentirseunica.web.servicio;

import com.sentirseunica.web.catalogo.ArmadorCatalogo;
import com.sentirseunica.web.catalogo.CatalogoArchivo;
import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.catalogo.LectorCatalogo;
import com.sentirseunica.web.catalogo.TextoBot;
import com.sentirseunica.web.dominio.Grupo;
import com.sentirseunica.web.dominio.Repositorios.GrupoRepositorio;
import com.sentirseunica.web.dominio.Repositorios.TratamientoRepositorio;
import com.sentirseunica.web.dominio.Tratamiento;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * El catálogo vivo: vive en la base de datos, se siembra desde {@code catalogo.json} la primera
 * vez y se exporta en el mismo formato para regenerar el sitio estático.
 */
@Service
public class CatalogoServicio {

    private static final Logger LOG = LoggerFactory.getLogger(CatalogoServicio.class);

    private final GrupoRepositorio grupos;
    private final TratamientoRepositorio tratamientos;
    private final CatalogoArchivo base;
    private volatile CatalogoVista cache;

    public CatalogoServicio(GrupoRepositorio grupos, TratamientoRepositorio tratamientos) {
        this.grupos = grupos;
        this.tratamientos = tratamientos;
        this.base = LectorCatalogo.delClasspath();
    }

    /** Si la base está vacía, copia el catálogo del jar. Devuelve cuántos tratamientos sembró. */
    @Transactional
    public int sembrarSiHaceFalta() {
        if (grupos.count() > 0) {
            return 0;
        }
        int orden = 0;
        int total = 0;
        for (CatalogoArchivo.Grupo g : base.grupos()) {
            Grupo grupo = grupos.save(new Grupo(g.id(), g.pilar(), g.titulo(), g.bajada(), orden++));
            for (CatalogoArchivo.Tratamiento t : g.tratamientos()) {
                Tratamiento nuevo = new Tratamiento(t.id(), grupo, t.nombre(), t.ordenONueve());
                nuevo.editar(t.nombre(), t.corto(), t.texto(), t.puntos() == null ? List.of() : t.puntos(), t.precio(),
                        t.nota(), t.sedes(), t.esPromocion(), t.esDestacado(), t.esVisible());
                tratamientos.save(nuevo);
                total++;
            }
        }
        cache = null;
        LOG.info("Catálogo sembrado desde {}: {} tratamientos", LectorCatalogo.RECURSO, total);
        return total;
    }

    /** El catálogo en el formato de {@code catalogo.json}, con lo editado en el panel. */
    @Transactional(readOnly = true)
    public CatalogoArchivo archivo() {
        Map<String, List<Tratamiento>> porGrupo = tratamientos.findAllByOrderByOrdenAsc().stream()
                .collect(Collectors.groupingBy(t -> t.getGrupo().getId()));
        List<CatalogoArchivo.Grupo> lista = new ArrayList<>();
        for (Grupo g : grupos.findAllByOrderByOrdenAsc()) {
            List<CatalogoArchivo.Tratamiento> ts = porGrupo.getOrDefault(g.getId(), List.of()).stream()
                    .sorted(Comparator.comparingInt(Tratamiento::getOrden))
                    .map(CatalogoServicio::aArchivo)
                    .toList();
            lista.add(new CatalogoArchivo.Grupo(g.getId(), g.getPilar(), g.getTitulo(), g.getBajada(), ts));
        }
        return base.conGrupos(lista);
    }

    public CatalogoVista vista() {
        CatalogoVista actual = cache;
        if (actual == null) {
            actual = ArmadorCatalogo.armar(archivo());
            if (!actual.todos().isEmpty()) {
                cache = actual;
            }
        }
        return actual;
    }

    public String textoBot() {
        return TextoBot.generar(vista());
    }

    @Transactional(readOnly = true)
    public Tratamiento tratamiento(String id) {
        return tratamientos.findById(id).orElseThrow(() -> new NoSuchElementException("No existe el tratamiento " + id));
    }

    @Transactional(readOnly = true)
    public List<Tratamiento> todosParaPanel() {
        return tratamientos.findAllByOrderByOrdenAsc();
    }

    @Transactional
    public Tratamiento editar(String id, EdicionTratamiento e) {
        return cambiar(id, t -> t.editar(e.getNombre().strip(), limpio(e.getCorto()), limpio(e.getTexto()), e.listaPuntos(),
                limpio(e.getPrecio()), limpio(e.getNota()), limpio(e.getSedes()), e.isPromocion(), e.isDestacado(), e.isVisible()));
    }

    @Transactional
    public Tratamiento alternar(String id, String que) {
        return cambiar(id, switch (que) {
            case "promocion" -> Tratamiento::alternarPromocion;
            case "destacado" -> Tratamiento::alternarDestacado;
            case "visible" -> Tratamiento::alternarVisible;
            default -> throw new IllegalArgumentException("No se puede alternar " + que);
        });
    }

    private Tratamiento cambiar(String id, Consumer<Tratamiento> cambio) {
        Tratamiento t = tratamiento(id);
        cambio.accept(t);
        Tratamiento guardado = tratamientos.save(t);
        cache = null;
        LOG.info("Tratamiento {} actualizado desde el panel", id);
        return guardado;
    }

    private static CatalogoArchivo.Tratamiento aArchivo(Tratamiento t) {
        return new CatalogoArchivo.Tratamiento(t.getId(), t.getNombre(), t.getCorto(), t.getTexto(),
                List.copyOf(t.getPuntos()), t.getPrecio(), t.getNota(), t.getSedes(), t.isPromocion(),
                t.isDestacado() ? Boolean.TRUE : null, t.isVisible() ? null : Boolean.FALSE, t.getOrden());
    }

    static String limpio(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
