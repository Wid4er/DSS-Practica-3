package es.ugr.dss.dssshop.adapter;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.model.ApiModels.Store;
import java.util.*;

public class StoreAdapter extends RecyclerView.Adapter<StoreAdapter.Holder> {
    public interface Action { void navigate(Store store); }
    private final List<Store> stores = new ArrayList<>(); private final Action action;
    public StoreAdapter(Action action) { this.action = action; }
    public void submit(List<Store> data) { stores.clear(); stores.addAll(data); notifyDataSetChanged(); }
    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_store, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull Holder h, int position) {
        Store s=stores.get(position); h.name.setText(s.name);
        h.coordinates.setText(h.itemView.getContext().getString(R.string.store_coordinates, s.latitude, s.longitude));
        h.directions.setOnClickListener(v -> action.navigate(s));
    }
    @Override public int getItemCount() { return stores.size(); }
    static class Holder extends RecyclerView.ViewHolder {
        TextView name, coordinates; Button directions;
        Holder(View v) { super(v); name=v.findViewById(R.id.txtStoreName); coordinates=v.findViewById(R.id.txtCoordinates); directions=v.findViewById(R.id.btnDirections); }
    }
}
