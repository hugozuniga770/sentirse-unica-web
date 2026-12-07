package com.sentirseunica.web.panel;

import com.sentirseunica.web.catalogo.CatalogoVista;
import com.sentirseunica.web.catalogo.LectorCatalogo;
import com.sentirseunica.web.dominio.Reserva;
import com.sentirseunica.web.dominio.Tratamiento;
import com.sentirseunica.web.servicio.CatalogoServicio;
import com.sentirseunica.web.servicio.EdicionTratamiento;
import com.sentirseunica.web.servicio.ReservaServicio;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Panel de la doctora: catálogo, reservas y exportación. */
@Controller
@RequestMapping("/panel")
public class PanelControlador {

    public static final ZoneId BOLIVIA = ZoneId.of("America/La_Paz");

    private final CatalogoServicio catalogo;
    private final ReservaServicio reservas;

    public PanelControlador(CatalogoServicio catalogo, ReservaServicio reservas) {
        this.catalogo = catalogo;
        this.reservas = reservas;
    }

    @ModelAttribute("zona")
    ZoneId zona() {
        return BOLIVIA;
    }

    @GetMapping("/entrar")
    public String entrar() {
        return "panel/entrar";
    }

    @GetMapping
    public String inicio(Model model) {
        CatalogoVista vista = catalogo.vista();
        List<Tratamiento> todos = catalogo.todosParaPanel();
        Map<String, List<Tratamiento>> porGrupo = new LinkedHashMap<>();
        vista.grupos().forEach(g -> porGrupo.put(g.titulo(), new java.util.ArrayList<>()));
        todos.forEach(t -> porGrupo.computeIfAbsent(t.getGrupo().getTitulo(), k -> new java.util.ArrayList<>()).add(t));
        Map<String, String> cintas = vista.todos().stream()
                .filter(t -> t.cinta() != null)
                .collect(Collectors.toMap(CatalogoVista.TratamientoVista::id, CatalogoVista.TratamientoVista::cinta));

        model.addAttribute("porGrupo", porGrupo);
        model.addAttribute("cintas", cintas);
        model.addAttribute("total", todos.size());
        model.addAttribute("promos", todos.stream().filter(Tratamiento::isPromocion).count());
        model.addAttribute("ocultos", todos.stream().filter(t -> !t.isVisible()).count());
        model.addAttribute("reservasNuevas", reservas.nuevas());
        model.addAttribute("ultimas", reservas.recientes(5));
        return "panel/inicio";
    }

    @GetMapping("/tratamientos/{id}")
    public String editar(@PathVariable String id, Model model) {
        Tratamiento t = catalogo.tratamiento(id);
        model.addAttribute("t", t);
        model.addAttribute("edicion", EdicionTratamiento.de(t));
        model.addAttribute("vista", catalogo.vista().porId(id));
        return "panel/tratamiento";
    }

    @PostMapping("/tratamientos/{id}")
    public String guardar(@PathVariable String id, @Valid @ModelAttribute("edicion") EdicionTratamiento edicion,
                          BindingResult errores, Model model, RedirectAttributes flash) {
        if (errores.hasErrors()) {
            model.addAttribute("t", catalogo.tratamiento(id));
            model.addAttribute("vista", catalogo.vista().porId(id));
            return "panel/tratamiento";
        }
        Tratamiento t = catalogo.editar(id, edicion);
        flash.addFlashAttribute("aviso", "Guardado: «" + t.getNombre() + "». La API ya muestra el cambio.");
        return "redirect:/panel";
    }

    @PostMapping("/tratamientos/{id}/alternar")
    public String alternar(@PathVariable String id, @RequestParam String que, RedirectAttributes flash) {
        Tratamiento t = catalogo.alternar(id, que);
        flash.addFlashAttribute("aviso", "Actualizado: «" + t.getNombre() + "».");
        return "redirect:/panel#" + id;
    }

    @GetMapping("/reservas")
    public String reservas(Model model) {
        model.addAttribute("reservas", reservas.recientes(200));
        model.addAttribute("estados", Reserva.Estado.values());
        return "panel/reservas";
    }

    @PostMapping("/reservas/{id}/estado")
    public String estado(@PathVariable long id, @RequestParam Reserva.Estado estado, RedirectAttributes flash) {
        reservas.cambiarEstado(id, estado);
        flash.addFlashAttribute("aviso", "Reserva #" + id + " marcada como " + estado.name().toLowerCase() + ".");
        return "redirect:/panel/reservas";
    }

    /** Descarga el catálogo editado para reemplazar backend/src/main/resources/catalogo.json y regenerar la web. */
    @GetMapping("/exportar/catalogo.json")
    public ResponseEntity<byte[]> exportarJson() {
        return descarga(LectorCatalogo.aJson(catalogo.archivo()), "catalogo.json", MediaType.APPLICATION_JSON);
    }

    @GetMapping("/exportar/catalogo-bot.txt")
    public ResponseEntity<byte[]> exportarBot() {
        return descarga(catalogo.textoBot(), "catalogo-bot.txt", new MediaType("text", "plain", StandardCharsets.UTF_8));
    }

    private static ResponseEntity<byte[]> descarga(String contenido, String nombre, MediaType tipo) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(tipo)
                .body(contenido.getBytes(StandardCharsets.UTF_8));
    }
}
