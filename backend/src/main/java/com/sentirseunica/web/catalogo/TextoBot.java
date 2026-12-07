package com.sentirseunica.web.catalogo;

import com.sentirseunica.web.catalogo.CatalogoVista.GrupoVista;
import com.sentirseunica.web.catalogo.CatalogoVista.TratamientoVista;

/**
 * Resumen del catálogo en texto plano para las instrucciones del bot de WhatsApp
 * (bot-whatsapp lo pega en «instrucciones extra» de la empresa).
 *
 * <p>Así, cuando alguien escribe «vi en la página web y quiero…», el bot conoce el mismo precio,
 * la misma nota y las mismas sedes que la persona acaba de ver.</p>
 */
public final class TextoBot {

    static final String CABECERA = "Catálogo de la página web sentirse-unica.com (es la misma información que ven los clientes; "
            + "úsala para responder con fluidez y vender, sobre todo las promociones y los tratamientos destacados). "
            + "Precio «según valoración» = la doctora da el precio en la valoración.";

    private TextoBot() {
    }

    public static String generar(CatalogoVista catalogo) {
        StringBuilder sb = new StringBuilder(CABECERA).append('\n');
        for (GrupoVista g : catalogo.grupos()) {
            if (g.tratamientos().isEmpty()) {
                continue;
            }
            sb.append('\n').append(g.titulo()).append(" (pilar ")
                    .append("fisioterapia".equals(g.pilar()) ? "Fisioterapia" : "Estética").append("):\n");
            for (TratamientoVista t : g.tratamientos()) {
                sb.append(linea(t)).append('\n');
            }
        }
        return sb.toString();
    }

    static String linea(TratamientoVista t) {
        StringBuilder sb = new StringBuilder("- ").append(t.nombre());
        if (CatalogoVista.PROMO.equals(t.cinta())) {
            sb.append(" [PROMOCIÓN]");
        } else if (CatalogoVista.DESTACADO.equals(t.cinta())) {
            sb.append(" [DESTACADO]");
        }
        sb.append(": ").append(t.tienePrecio() ? t.precio() : "según valoración").append('.');
        agregarFrase(sb, t.nota());
        agregarFrase(sb, t.corto());
        agregarFrase(sb, t.texto());
        if (!t.puntos().isEmpty()) {
            sb.append(" Puntos clave: ").append(String.join("; ", t.puntos())).append('.');
        }
        if (t.sedes() != null && !t.sedes().isBlank()) {
            sb.append(" Sede: ").append(t.sedes()).append('.');
        }
        return sb.toString();
    }

    private static void agregarFrase(StringBuilder sb, String frase) {
        if (frase == null || frase.isBlank()) {
            return;
        }
        String f = frase.trim();
        sb.append(' ').append(f);
        if (!f.endsWith(".") && !f.endsWith("!") && !f.endsWith("?")) {
            sb.append('.');
        }
    }
}
