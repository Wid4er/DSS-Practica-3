package com.ejemplo.practica1.model;
import jakarta.persistence.*;

@Entity
public class Store {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String name;
    private double latitude;
    private double longitude;
    private String address;
    protected Store() { }
    public Store(String name, double latitude, double longitude, String address) {
        this.name = name; this.latitude = latitude; this.longitude = longitude; this.address = address;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public String getAddress() { return address; }
}
