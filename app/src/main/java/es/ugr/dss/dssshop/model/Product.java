package es.ugr.dss.dssshop.model;
import java.math.BigDecimal;

public class Product {
    private Long id;
    private String name;
    private BigDecimal price;
    private String imageUrl;
    public Product(Long id, String name, BigDecimal price, String imageUrl) {
        this.id = id; this.name = name; this.price = price; this.imageUrl = imageUrl;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public String getImageUrl() { return imageUrl; }
    public boolean isValid() {
        return id != null && id > 0 && name != null && !name.trim().isEmpty() && price != null && price.signum() > 0;
    }
}
