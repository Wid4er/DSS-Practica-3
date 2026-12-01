package es.ugr.dss.dssshop;
import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import es.ugr.dss.dssshop.adapter.ProductAdapter;
import es.ugr.dss.dssshop.model.Product;
import es.ugr.dss.dssshop.ui.*;
import java.util.*;
import retrofit2.Call;

public class MainActivity extends BaseActivity {
    private ProductAdapter adapter;
    private List<Product> catalogue = new ArrayList<>();
    private EditText search; private TextView status, count; private Button cart, session, admin;
    private Call<List<Product>> loading;
    private String loadError;
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); insets(R.id.root);
        if(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE) {
            findViewById(R.id.txtHeadline).setVisibility(View.GONE); findViewById(R.id.txtIntro).setVisibility(View.GONE);
        }
        search=findViewById(R.id.txtSearch); status=findViewById(R.id.txtStatus); count=findViewById(R.id.txtCount);
        cart=findViewById(R.id.btnCart); session=findViewById(R.id.btnSession); admin=findViewById(R.id.btnAdmin);
        RecyclerView list=findViewById(R.id.recyclerProducts);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter=new ProductAdapter(shop().api, false, p -> {
            try { shop().cart.add(p); cart.setText(getString(R.string.cart_button, shop().cart.count())); message(getString(R.string.added, p.getName())); }
            catch (IllegalStateException | IllegalArgumentException e) { message(e.getMessage()); }
        });
        list.setAdapter(adapter);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int c,int after) { }
            public void onTextChanged(CharSequence s,int start,int before,int c) { filter(); }
            public void afterTextChanged(Editable s) { }
        });
        cart.setOnClickListener(v -> startActivity(new Intent(this, CartActivity.class)));
        findViewById(R.id.btnMaps).setOnClickListener(v -> startActivity(new Intent(this, MapsActivity.class)));
        admin.setOnClickListener(v -> startActivity(new Intent(this, AdminActivity.class)));
        session.setOnClickListener(v -> {
            if (shop().session.isLoggedIn()) { shop().logout(); refreshSession(); }
            else startActivity(new Intent(this, LoginActivity.class));
        });
        findViewById(R.id.btnRetry).setOnClickListener(v -> loadProducts());
    }
    @Override protected void onResume() { super.onResume(); refreshSession(); loadProducts(); }
    private void refreshSession() {
        cart.setText(getString(R.string.cart_button, shop().cart.count()));
        session.setText(shop().session.isLoggedIn() ? R.string.logout : R.string.login);
        admin.setVisibility(shop().session.isAdmin() ? View.VISIBLE : View.GONE);
    }
    private void loadProducts() {
        if (loading != null) loading.cancel();
        loadError=null; findViewById(R.id.progress).setVisibility(View.VISIBLE); status.setVisibility(View.VISIBLE); status.setText(R.string.loading);
        findViewById(R.id.btnRetry).setVisibility(View.GONE);
        loading=shop().api.products().getProducts();
        request(loading,(body,code,error) -> {
            findViewById(R.id.progress).setVisibility(View.GONE); refreshSession();
            if (error != null || body == null || body.stream().anyMatch(p -> p == null || !p.isValid())) {
                loadError=error == null ? getString(R.string.invalid_response) : error; status.setText(loadError);
                findViewById(R.id.btnRetry).setVisibility(View.VISIBLE); return;
            }
            catalogue=new ArrayList<>(body); shop().cart.reconcile(catalogue); filter();
        });
    }
    private void filter() {
        String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Product> filtered=new ArrayList<>();
        for (Product p:catalogue) if (p.getName().toLowerCase(Locale.ROOT).contains(query)) filtered.add(p);
        adapter.submit(filtered); count.setText(getResources().getQuantityString(R.plurals.product_count,filtered.size(),filtered.size()));
        status.setText(loadError!=null ? loadError : filtered.isEmpty() ? getString(R.string.empty_catalogue) : "");
        status.setVisibility(status.getText().length()==0 ? View.GONE : View.VISIBLE);
    }
}
