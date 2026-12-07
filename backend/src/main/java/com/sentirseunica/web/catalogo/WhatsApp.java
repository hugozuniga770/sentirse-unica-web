package com.sentirseunica.web.catalogo;

import java.nio.charset.StandardCharsets;

/**
 * Enlaces {@code wa.me} hacia el número del negocio, donde contesta el bot.
 *
 * <p>Los mensajes empiezan con «vi en la página web»: el bot los reconoce y responde con el
 * precio y la forma de agendar del tratamiento elegido.</p>
 */
public final class WhatsApp {

    public static final String NUMERO = "59175013150";
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();

    private WhatsApp() {
    }

    public static String enlace(String texto) {
        return "https://wa.me/" + NUMERO + "?text=" + codificar(texto);
    }

    /** Mensaje del botón «Lo quiero» de cada tarjeta. */
    public static String mensajeLoQuiero(String nombre, String precio) {
        if (precio != null && !precio.isBlank()) {
            return "Hola, vi en la página web y quiero: " + nombre + " (" + precio + "). ¿Me dan más información para agendar?";
        }
        return "Hola, vi en la página web y quiero: " + nombre + ". ¿Cuánto cuesta y cómo agendo?";
    }

    /**
     * Codifica como {@code urllib.parse.quote}: deja letras, dígitos, {@code -_.~/} y codifica
     * el resto en UTF-8 con {@code %XX} (el espacio queda {@code %20}, nunca {@code +}).
     */
    static String codificar(String texto) {
        StringBuilder sb = new StringBuilder();
        for (byte b : texto.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xFF;
            boolean libre = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                    || c == '-' || c == '_' || c == '.' || c == '~' || c == '/';
            if (libre) {
                sb.append((char) c);
            } else {
                sb.append('%').append(HEX[c >> 4]).append(HEX[c & 0xF]);
            }
        }
        return sb.toString();
    }
}
