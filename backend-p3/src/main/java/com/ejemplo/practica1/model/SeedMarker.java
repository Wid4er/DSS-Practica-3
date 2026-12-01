package com.ejemplo.practica1.model;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class SeedMarker {
    @Id private String id;
    protected SeedMarker() { }
    public SeedMarker(String id) { this.id = id; }
}
