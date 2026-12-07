package com.sentirseunica.web.servicio;

import com.sentirseunica.web.dominio.Tratamiento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Arrays;
import java.util.List;

/**
 * Formulario de edición del panel (JavaBean para que Thymeleaf y Spring lo enlacen campo por campo).
 * Los puntos clave van uno por línea; el precio vacío significa «según valoración».
 */
public class EdicionTratamiento {

    @NotBlank(message = "El nombre no puede quedar vacío")
    @Size(max = 120)
    private String nombre;

    @Size(max = 600)
    private String corto;

    @Size(max = 4000)
    private String texto;

    @Size(max = 4000)
    private String puntos;

    @Pattern(regexp = "^$|^Bs [0-9][0-9.]*$", message = "Escribe el precio como «Bs 350» o «Bs 2.100», o déjalo vacío")
    private String precio;

    @Size(max = 600)
    private String nota;

    @Size(max = 200)
    private String sedes;

    private boolean promocion;
    private boolean destacado;
    private boolean visible = true;

    public static EdicionTratamiento de(Tratamiento t) {
        EdicionTratamiento e = new EdicionTratamiento();
        e.nombre = t.getNombre();
        e.corto = t.getCorto();
        e.texto = t.getTexto();
        e.puntos = String.join("\n", t.getPuntos());
        e.precio = t.getPrecio() == null ? "" : t.getPrecio();
        e.nota = t.getNota();
        e.sedes = t.getSedes();
        e.promocion = t.isPromocion();
        e.destacado = t.isDestacado();
        e.visible = t.isVisible();
        return e;
    }

    public List<String> listaPuntos() {
        if (puntos == null) {
            return List.of();
        }
        return Arrays.stream(puntos.split("\\R")).map(String::strip).filter(s -> !s.isEmpty()).toList();
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorto() {
        return corto;
    }

    public void setCorto(String corto) {
        this.corto = corto;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public String getPuntos() {
        return puntos;
    }

    public void setPuntos(String puntos) {
        this.puntos = puntos;
    }

    public String getPrecio() {
        return precio;
    }

    public void setPrecio(String precio) {
        this.precio = precio;
    }

    public String getNota() {
        return nota;
    }

    public void setNota(String nota) {
        this.nota = nota;
    }

    public String getSedes() {
        return sedes;
    }

    public void setSedes(String sedes) {
        this.sedes = sedes;
    }

    public boolean isPromocion() {
        return promocion;
    }

    public void setPromocion(boolean promocion) {
        this.promocion = promocion;
    }

    public boolean isDestacado() {
        return destacado;
    }

    public void setDestacado(boolean destacado) {
        this.destacado = destacado;
    }

    public boolean isVisible() {
        return visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }
}
