package es.ugr.dss.dssshop.model;
import java.math.BigDecimal;
import java.util.List;

public final class ApiModels {
    private ApiModels() { }
    public static class Identity {
        public String username;
        public List<String> roles;
        public boolean isAdmin() { return roles != null && roles.contains("ADMIN"); }
    }
    public static class Store {
        public Long id;
        public String name, address;
        public double latitude, longitude;
        public boolean demonstration;
        public boolean isValid() {
            return id != null && name != null && Double.isFinite(latitude) && Double.isFinite(longitude)
                    && Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180;
        }
    }
    public static class ProductInput {
        public final String name, imageUrl;
        public final BigDecimal price;
        public ProductInput(String name, BigDecimal price, String imageUrl) {
            this.name = name; this.price = price; this.imageUrl = imageUrl;
        }
    }
    public static class OrderItem {
        public final Long productId;
        public final int quantity;
        public OrderItem(Long productId, int quantity) { this.productId = productId; this.quantity = quantity; }
    }
    public static class OrderInput {
        public final String requestId;
        public final List<OrderItem> items;
        public OrderInput(String requestId, List<OrderItem> items) { this.requestId = requestId; this.items = items; }
    }
    public static class OrderResult {
        public Long orderId;
        public String requestId, status, createdAt;
        public BigDecimal total;
        public List<OrderLineResult> items;
        public boolean isConfirmed(String expectedRequestId) {
            return orderId != null && orderId > 0 && "CONFIRMED".equals(status)
                    && expectedRequestId.equals(requestId) && total != null && total.signum() > 0
                    && items != null && !items.isEmpty();
        }
    }
    public static class OrderLineResult {
        public Long productId;
        public String name;
        public BigDecimal unitPrice, subtotal;
        public int quantity;
    }
}
