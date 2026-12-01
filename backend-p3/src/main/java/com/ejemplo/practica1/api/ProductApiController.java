package com.ejemplo.practica1.api;

import com.ejemplo.practica1.model.Product;
import com.ejemplo.practica1.service.ProductService;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import static com.ejemplo.practica1.api.ApiModels.*;

@RestController
@RequestMapping("/api/products")
public class ProductApiController {
    private final ProductService products;
    public ProductApiController(ProductService products) { this.products = products; }

    @GetMapping
    public List<ProductResponse> list(@RequestParam(defaultValue = "") String name) {
        return (name.isBlank() ? products.getAllProducts() : products.searchProducts(name.trim()))
                .stream().map(ProductApiController::response).toList();
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable Long id) {
        return response(products.getProductById(id).orElseThrow(() -> ApiException.missing("Producto inexistente")));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductInput input) {
        Product p = new Product();
        p.setName(input.name().trim());
        p.setPrice(input.price().doubleValue());
        p.setImageUrl(input.imageUrl() == null || input.imageUrl().isBlank() ? null : input.imageUrl());
        Product saved = products.saveProduct(p);
        return ResponseEntity.created(URI.create("/api/products/" + saved.getId())).body(response(saved));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (products.getProductById(id).isEmpty()) throw ApiException.missing("Producto inexistente");
        products.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }

    public static ProductResponse response(Product p) {
        return new ProductResponse(p.getId(), p.getName(),
                BigDecimal.valueOf(p.getPrice()).setScale(2, RoundingMode.HALF_UP), p.getImageUrl());
    }
}
