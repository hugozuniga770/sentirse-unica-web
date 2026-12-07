package com.sentirseunica.web.dominio;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Un tratamiento editable desde el panel. */
@Entity
@Table(name = "tratamiento")
public class Tratamiento {

    @Id
    @Column(length = 60)
    private String id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "grupo_id")
    private Grupo grupo;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(length = 600)
    private String corto;

    @Column(length = 4000)
    private String texto;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tratamiento_punto", joinColumns = @JoinColumn(name = "tratamiento_id"))
    @OrderColumn(name = "posicion")
    @Column(name = "texto", length = 600)
    private List<String> puntos = new ArrayList<>();

    /** Texto libre ("Bs 2.100"). {@code null} = «según valoración». */
    @Column(length = 60)
    private String precio;

    @Column(length = 600)
    private String nota;

    @Column(length = 200)
    private String sedes;

    private boolean promocion;
    private boolean destacado;
    private boolean visible = true;
    private int orden;
    private Instant actualizado;

    protected Tratamiento() {
    }

    public Tratamiento(String id, Grupo grupo, String nombre, int orden) {
        this.id = id;
        this.grupo = grupo;
        this.nombre = nombre;
        this.orden = orden;
        this.actualizado = Instant.now();
    }

    /** Aplica los datos editables (lo que la doctora puede cambiar desde el panel). */
    public void editar(String nombre, String corto, String texto, List<String> puntos, String precio, String nota,
                       String sedes, boolean promocion, boolean destacado, boolean visible) {
        this.nombre = nombre;
        this.corto = corto;
        this.texto = texto;
        this.puntos = new ArrayList<>(puntos);
        this.precio = precio;
        this.nota = nota;
        this.sedes = sedes;
        this.promocion = promocion;
        this.destacado = destacado;
        this.visible = visible;
        this.actualizado = Instant.now();
    }

    public void alternarPromocion() {
        promocion = !promocion;
        actualizado = Instant.now();
    }

    public void alternarDestacado() {
        destacado = !destacado;
        actualizado = Instant.now();
    }

    public void alternarVisible() {
        visible = !visible;
        actualizado = Instant.now();
    }

    public String getId() {
        return id;
    }

    public Grupo getGrupo() {
        return grupo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCorto() {
        return corto;
    }

    public String getTexto() {
        return texto;
    }

    public List<String> getPuntos() {
        return puntos;
    }

    public String getPrecio() {
        return precio;
    }

    public String getNota() {
        return nota;
    }

    public String getSedes() {
        return sedes;
    }

    public boolean isPromocion() {
        return promocion;
    }

    public boolean isDestacado() {
        return destacado;
    }

    public boolean isVisible() {
        return visible;
    }

    public int getOrden() {
        return orden;
    }

    public Instant getActualizado() {
        return actualizado;
    }
}
