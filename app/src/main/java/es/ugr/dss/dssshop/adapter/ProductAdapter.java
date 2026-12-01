package es.ugr.dss.dssshop.adapter;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.*;
import com.bumptech.glide.request.target.Target;
import android.graphics.drawable.Drawable;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.api.ApiClient;
import es.ugr.dss.dssshop.model.Product;
import es.ugr.dss.dssshop.util.Money;
import java.util.*;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {
    public interface Action { void run(Product product); }
    private final List<Product> products = new ArrayList<>();
    private final ApiClient api;
    private final Action action;
    private final boolean management;
    public ProductAdapter(ApiClient api, boolean management, Action action) {
        this.api = api; this.management = management; this.action = action;
    }
    public void submit(List<Product> data) { products.clear(); products.addAll(data); notifyDataSetChanged(); }
    @NonNull @Override public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new ProductViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product, parent, false));
    }
    @Override public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product product = products.get(position); holder.boundId = product.getId();
        holder.image.setContentDescription(holder.itemView.getContext().getString(R.string.product_image,product.getName()));
        holder.name.setText(product.getName()); holder.price.setText(Money.format(product.getPrice()));
        holder.add.setText(management ? R.string.delete : R.string.add);
        holder.add.setContentDescription(holder.itemView.getContext().getString(
                management ? R.string.delete_named : R.string.add_named, product.getName()));
        // Capturar el producto vinculado evita confundir filas recicladas con una posición antigua.
        holder.add.setOnClickListener(v -> action.run(product));
        boolean illustration = product.getImageUrl() != null && product.getImageUrl().startsWith("/images/");
        holder.caption.setText(product.getImageUrl() == null ? R.string.no_image :
                illustration ? R.string.image_demo : R.string.product_photo);
        Glide.with(holder.itemView).load(api.imageUrl(product.getImageUrl()))
                .placeholder(R.drawable.image_placeholder).error(R.drawable.image_placeholder)
                .listener(new RequestListener<Drawable>() {
                    @Override public boolean onLoadFailed(GlideException e, Object model, Target<Drawable> target, boolean first) {
                        if (product.getId().equals(holder.boundId)) holder.caption.setText(R.string.no_image);
                        return false;
                    }
                    @Override public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource source, boolean first) {
                        return false;
                    }
                }).into(holder.image);
    }
    @Override public int getItemCount() { return products.size(); }
    static class ProductViewHolder extends RecyclerView.ViewHolder {
        final TextView name, price, caption; final Button add; final ImageView image; Long boundId;
        ProductViewHolder(View view) {
            super(view); name = view.findViewById(R.id.txtProductName); price = view.findViewById(R.id.txtProductPrice);
            caption = view.findViewById(R.id.txtImageCaption); add = view.findViewById(R.id.btnAddToCart);
            image = view.findViewById(R.id.imgProduct);
        }
    }
}
