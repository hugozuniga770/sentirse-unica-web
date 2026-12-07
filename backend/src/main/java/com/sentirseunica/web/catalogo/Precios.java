package com.sentirseunica.web.catalogo;

/** Utilidades para los precios escritos a mano ("Bs 2.100", "Bs 350"). */
public final class Precios {

    /** Desde este monto un tratamiento lleva la cinta «Destacado» aunque nadie la marque. */
    public static final long UMBRAL_DESTACADO = 2_000;

    private Precios() {
    }

    /** Monto en bolivianos a partir del texto: solo cuenta los dígitos. Sin precio devuelve 0. */
    public static long monto(String precio) {
        if (precio == null) {
            return 0;
        }
        String digitos = precio.replaceAll("\\D", "");
        if (digitos.isEmpty() || digitos.length() > 12) {
            return 0;
        }
        return Long.parseLong(digitos);
    }

    /** Primera oración de la nota, para el pie de cada tarjeta. */
    public static String notaCorta(String nota) {
        String base = (nota == null || nota.isBlank()) ? "precio de referencia" : nota;
        int punto = base.indexOf('.');
        return punto < 0 ? base : base.substring(0, punto);
    }
}
