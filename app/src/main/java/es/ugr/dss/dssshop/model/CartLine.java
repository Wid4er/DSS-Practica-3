package es.ugr.dss.dssshop.model;
import java.math.BigDecimal;

public class CartLine {
    private Product product;
    private int quantity;
    private boolean available;
    public CartLine(Product product, int quantity, boolean available) {
        this.product = product; this.quantity = quantity; this.available = available;
    }
    public Product getProduct() { return product; }
    public int getQuantity() { return quantity; }
    public boolean isAvailable() { return available; }
    public BigDecimal getSubtotal() { return product.getPrice().multiply(BigDecimal.valueOf(quantity)); }
}
