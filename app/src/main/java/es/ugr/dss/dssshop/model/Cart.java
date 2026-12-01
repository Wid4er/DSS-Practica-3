package es.ugr.dss.dssshop.model;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/** Estado independiente de Android para probar cantidades, restauración y dinero. */
public class Cart {
    private final LinkedHashMap<Long, CartLine> lines = new LinkedHashMap<>();
    public void add(Product product) {
        if (product == null || !product.isValid()) throw new IllegalArgumentException("Producto inválido");
        if (!lines.containsKey(product.getId()) && lines.size() >= 100)
            throw new IllegalStateException("Máximo 100 productos distintos");
        CartLine old = lines.get(product.getId());
        int quantity = old == null ? 1 : old.getQuantity() + 1;
        if (quantity > 99) throw new IllegalStateException("Máximo 99 unidades por producto");
        lines.put(product.getId(), new CartLine(product, quantity, true));
    }
    public void change(Long id, int delta) {
        CartLine line = lines.get(id);
        if (line == null) return;
        int quantity = line.getQuantity() + delta;
        if (quantity > 99) throw new IllegalStateException("Máximo 99 unidades por producto");
        if (quantity <= 0) lines.remove(id);
        else lines.put(id, new CartLine(line.getProduct(), quantity, line.isAvailable()));
    }
    public void remove(Long id) { lines.remove(id); }
    public void clear() { lines.clear(); }
    public List<CartLine> lines() { return new ArrayList<>(lines.values()); }
    public int count() { return lines.values().stream().mapToInt(CartLine::getQuantity).sum(); }
    public BigDecimal total() {
        return lines.values().stream().map(CartLine::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
    public boolean canCheckout() { return !lines.isEmpty() && lines.values().stream().allMatch(CartLine::isAvailable); }
    public void reconcile(List<Product> catalogue) {
        Map<Long, Product> current = new HashMap<>();
        for (Product p : catalogue) if (p != null && p.isValid()) current.put(p.getId(), p);
        lines.replaceAll((id, line) -> new CartLine(current.getOrDefault(id, line.getProduct()),
                line.getQuantity(), current.containsKey(id)));
    }
    public void restore(List<CartLine> stored) {
        clear();
        if (stored == null || stored.size() > 100) throw new IllegalArgumentException("Carrito inválido");
        for (CartLine line : stored) {
            if (line == null || line.getProduct() == null || !line.getProduct().isValid()
                    || line.getQuantity() < 1 || line.getQuantity() > 99 || lines.containsKey(line.getProduct().getId())) {
                clear(); throw new IllegalArgumentException("Carrito inválido");
            }
            lines.put(line.getProduct().getId(), line);
        }
    }
}
