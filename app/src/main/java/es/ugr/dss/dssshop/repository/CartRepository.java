package es.ugr.dss.dssshop.repository;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import es.ugr.dss.dssshop.model.*;
import java.math.BigDecimal;
import java.util.List;

public class CartRepository {
    private final Cart cart = new Cart();
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();
    private boolean locked;
    public CartRepository(SharedPreferences preferences) {
        this.preferences = preferences;
        try {
            cart.restore(gson.fromJson(preferences.getString("cart", "[]"),
                    new TypeToken<List<CartLine>>() { }.getType()));
        } catch (RuntimeException invalidStoredState) { cart.clear(); save(); }
    }
    public void add(Product p) { checkUnlocked(); cart.add(p); save(); }
    public void change(Long id, int delta) { checkUnlocked(); cart.change(id, delta); save(); }
    public void remove(Long id) { checkUnlocked(); cart.remove(id); save(); }
    public void clear() { checkUnlocked(); cart.clear(); save(); }
    public void reconcile(List<Product> products) { if (!locked) { cart.reconcile(products); save(); } }
    public List<CartLine> lines() { return cart.lines(); }
    public int count() { return cart.count(); }
    public BigDecimal total() { return cart.total(); }
    public boolean canCheckout() { return cart.canCheckout(); }
    public boolean isLocked() { return locked; }
    public void setLocked(boolean locked) { this.locked = locked; }
    public boolean completeConfirmedOrder() {
        // Una sola escritura evita olvidar la clave antes de vaciar el carrito tras un cierre del proceso.
        if (!preferences.edit().remove("pendingOrder").putString("cart", "[]").commit()) return false;
        locked = false; cart.clear(); return true;
    }
    private void checkUnlocked() {
        if (locked) throw new IllegalStateException("Resuelve primero el pedido pendiente en Confirmar pedido");
    }
    private void save() { preferences.edit().putString("cart", gson.toJson(cart.lines())).apply(); }
}
