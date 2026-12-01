package com.ejemplo.practica1.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_order", uniqueConstraints =
    @UniqueConstraint(name = "uk_order_owner_request", columnNames = {"owner_name", "request_id"}))
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "owner_name", nullable = false) private String owner;
    @Column(name = "request_id", nullable = false, length = 36) private String requestId;
    @Column(nullable = false, length = 4000) private String fingerprint;
    @Column(nullable = false) private Instant createdAt;
    @Column(nullable = false, precision = 16, scale = 2) private BigDecimal total;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderLine> items = new ArrayList<>();

    protected CustomerOrder() { }
    public CustomerOrder(String owner, String requestId, String fingerprint) {
        this.owner = owner; this.requestId = requestId; this.fingerprint = fingerprint;
        this.createdAt = Instant.now(); this.total = BigDecimal.ZERO.setScale(2);
    }
    public void addLine(Long productId, String name, BigDecimal price, int quantity) {
        items.add(new OrderLine(this, productId, name, price, quantity));
        total = total.add(price.multiply(BigDecimal.valueOf(quantity)));
    }
    public Long getId() { return id; }
    public String getOwner() { return owner; }
    public String getRequestId() { return requestId; }
    public String getFingerprint() { return fingerprint; }
    public Instant getCreatedAt() { return createdAt; }
    public BigDecimal getTotal() { return total; }
    public List<OrderLine> getItems() { return items; }
}
