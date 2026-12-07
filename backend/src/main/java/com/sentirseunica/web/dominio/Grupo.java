package com.sentirseunica.web.dominio;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Grupo de tratamientos (piso pélvico, rehabilitación, facial, peso, corporal) dentro de un pilar. */
@Entity
@Table(name = "grupo")
public class Grupo {

    @Id
    @Column(length = 60)
    private String id;

    @Column(nullable = false, length = 30)
    private String pilar;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(length = 1000)
    private String bajada;

    private int orden;

    protected Grupo() {
    }

    public Grupo(String id, String pilar, String titulo, String bajada, int orden) {
        this.id = id;
        this.pilar = pilar;
        this.titulo = titulo;
        this.bajada = bajada;
        this.orden = orden;
    }

    public String getId() {
        return id;
    }

    public String getPilar() {
        return pilar;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getBajada() {
        return bajada;
    }

    public int getOrden() {
        return orden;
    }
}
