package com.ejemplo.practica1.model;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
public class OrderLine {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    // Instantánea: productId no es una FK; borrar el catálogo no borra la historia.
    @Column(nullable = false) private Long productId;
    @Column(nullable = false) private String name;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false) private int quantity;
    protected OrderLine() { }
    public OrderLine(CustomerOrder order, Long productId, String name, BigDecimal unitPrice, int quantity) {
        this.order = order; this.productId = productId; this.name = name;
        this.unitPrice = unitPrice; this.quantity = quantity;
    }
    public Long getProductId() { return productId; }
    public String getName() { return name; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
}
