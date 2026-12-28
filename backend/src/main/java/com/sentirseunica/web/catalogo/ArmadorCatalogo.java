package com.sentirseunica.web.catalogo;

import com.sentirseunica.web.catalogo.CatalogoVista.GrupoVista;
import com.sentirseunica.web.catalogo.CatalogoVista.TratamientoVista;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Convierte el catálogo crudo en la vista ordenada. Es Java puro (sin Spring) para que el
 * generador del sitio lo use igual que el servidor.
 *
 * <p>Reglas de la doctora:</p>
 * <ul>
 *   <li>Las promociones van primero y llevan la cinta «Promo».</li>
 *   <li>Después se ordena del más caro al más barato: se promocionan más los tratamientos de mayor valor.</li>
 *   <li>Desde Bs 2.000 (o si se marca a mano) aparece la cinta dorada «Destacado».</li>
 *   <li>Lo que no tiene precio se muestra como «Según valoración».</li>
 * </ul>
 */
public final class ArmadorCatalogo {

    private ArmadorCatalogo() {
    }

    public static CatalogoVista armar(CatalogoArchivo archivo) {
        List<GrupoVista> grupos = new ArrayList<>();
        for (CatalogoArchivo.Grupo g : archivo.grupos()) {
            List<TratamientoVista> lista = new ArrayList<>();
            for (CatalogoArchivo.Tratamiento t : g.tratamientos()) {
                if (t.esVisible()) {
                    lista.add(vista(g, t));
                }
            }
            lista.sort(CatalogoVista.ORDEN);
            grupos.add(new GrupoVista(g.id(), g.pilar(), g.titulo(), g.bajada(), List.copyOf(lista)));
        }
        List<CatalogoVista.PromoVista> promos = new ArrayList<>();
        if (archivo.portada() != null) {
            for (CatalogoArchivo.Portada p : archivo.portada()) {
                grupos.stream().flatMap(g -> g.tratamientos().stream())
                        .filter(t -> t.id().equals(p.tratamiento()) && t.esPromo() && t.tienePrecio())
                        .findFirst()
                        .ifPresent(t -> promos.add(new CatalogoVista.PromoVista(p.etiqueta(), p.titulo(), p.subtitulo(),
                                p.incluye() == null ? List.of() : List.copyOf(p.incluye()), p.nota(), t)));
            }
        }
        Map<String, CatalogoArchivo.Video> videos = archivo.videos() == null ? Map.of() : archivo.videos().stream()
                .collect(Collectors.toUnmodifiableMap(CatalogoArchivo.Video::tratamiento, Function.identity()));
        return new CatalogoVista(List.copyOf(grupos), List.copyOf(promos), videos,
                archivo.pilares() == null ? Map.of() : archivo.pilares());
    }

    static TratamientoVista vista(CatalogoArchivo.Grupo g, CatalogoArchivo.Tratamiento t) {
        String precio = (t.precio() == null || t.precio().isBlank()) ? null : t.precio().trim();
        long monto = Precios.monto(precio);
        String cinta = null;
        if (t.esPromocion()) {
            cinta = CatalogoVista.PROMO;
        } else if (t.esDestacado() || monto >= Precios.UMBRAL_DESTACADO) {
            cinta = CatalogoVista.DESTACADO;
        }
        return new TratamientoVista(t.id(), g.id(), g.titulo(), g.pilar(), t.nombre(), t.corto(), t.texto(),
                t.puntos() == null ? List.of() : List.copyOf(t.puntos()), precio, t.nota(), Precios.notaCorta(t.nota()),
                t.sedes(), cinta, monto, t.ordenONueve(),
                WhatsApp.enlace(WhatsApp.mensajeLoQuiero(t.nombre(), precio)));
    }
}
