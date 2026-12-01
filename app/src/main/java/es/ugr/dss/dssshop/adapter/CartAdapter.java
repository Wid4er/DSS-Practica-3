package es.ugr.dss.dssshop.adapter;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.model.CartLine;
import es.ugr.dss.dssshop.util.Money;
import java.util.*;

public class CartAdapter extends RecyclerView.Adapter<CartAdapter.Holder> {
    public interface Action { void change(Long id, int delta); void remove(Long id); }
    private final List<CartLine> lines = new ArrayList<>(); private final Action action; private boolean locked;
    public CartAdapter(Action action) { this.action = action; }
    public void submit(List<CartLine> data, boolean locked) { lines.clear(); lines.addAll(data); this.locked = locked; notifyDataSetChanged(); }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_cart, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder h, int position) {
        var line = lines.get(position); var p = line.getProduct();
        h.name.setText(p.getName()); h.price.setText(h.itemView.getContext().getString(R.string.unit_price, Money.format(p.getPrice())));
        h.quantity.setText(String.valueOf(line.getQuantity())); h.subtotal.setText(Money.format(line.getSubtotal()));
        h.unavailable.setVisibility(line.isAvailable() ? View.GONE : View.VISIBLE);
        h.minus.setEnabled(!locked); h.plus.setEnabled(!locked && line.isAvailable()); h.remove.setEnabled(!locked);
        h.minus.setContentDescription(h.itemView.getContext().getString(R.string.decrease_named, p.getName()));
        h.plus.setContentDescription(h.itemView.getContext().getString(R.string.increase_named, p.getName()));
        h.minus.setOnClickListener(v -> action.change(p.getId(), -1)); h.plus.setOnClickListener(v -> action.change(p.getId(), 1));
        h.remove.setOnClickListener(v -> action.remove(p.getId()));
    }
    @Override public int getItemCount() { return lines.size(); }
    static class Holder extends RecyclerView.ViewHolder {
        TextView name, price, quantity, subtotal, unavailable; Button minus, plus, remove;
        Holder(View v) {
            super(v); name=v.findViewById(R.id.txtProductName); price=v.findViewById(R.id.txtUnitPrice);
            quantity=v.findViewById(R.id.txtQuantity); subtotal=v.findViewById(R.id.txtSubtotal);
            unavailable=v.findViewById(R.id.txtUnavailable); minus=v.findViewById(R.id.btnMinus);
            plus=v.findViewById(R.id.btnPlus); remove=v.findViewById(R.id.btnRemove);
        }
    }
}
