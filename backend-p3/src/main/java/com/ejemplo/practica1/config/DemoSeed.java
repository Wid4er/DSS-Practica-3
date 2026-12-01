package com.ejemplo.practica1.config;
import com.ejemplo.practica1.model.*;
import com.ejemplo.practica1.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "p3.seed-enabled", havingValue = "true", matchIfMissing = true)
public class DemoSeed implements ApplicationRunner {
    private final ProductRepo products;
    private final StoreRepo stores;
    private final SeedMarkerRepo markers;
    public DemoSeed(ProductRepo products, StoreRepo stores, SeedMarkerRepo markers) {
        this.products = products; this.stores = stores; this.markers = markers;
    }
    @Override @Transactional
    public void run(ApplicationArguments ignored) {
        // El marcador evita resucitar productos que un administrador haya eliminado.
        if (markers.existsById("demo-v1")) return;
        if (products.count() == 0) {
            add("Aceite de oliva 1 L", 9.95, "aceite");
            add("Cafe molido 250 g", 3.40, "cafe");
            add("Miel 500 g", 6.20, "miel");
            add("Pan de pueblo 800 g", 2.80, "pan");
            add("Queso Pera 400 g", 8.75, "queso");
        }
        if (stores.count() == 0) {
            stores.save(new Store("Almacén Centro · demostración", 37.1760, -3.5985, "Punto ficticio en Granada"));
            stores.save(new Store("Almacén Norte · demostración", 37.1930, -3.6100, "Punto ficticio en Granada"));
            stores.save(new Store("Almacén Sur · demostración", 37.1600, -3.6020, "Punto ficticio en Granada"));
        }
        markers.save(new SeedMarker("demo-v1"));
    }
    private void add(String name, double price, String image) {
        Product p = new Product(); p.setName(name); p.setPrice(price);
        p.setImageUrl("/images/" + image + ".png"); products.save(p);
    }
}
