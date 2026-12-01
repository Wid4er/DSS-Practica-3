package es.ugr.dss.dssshop.ui;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.*;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.adapter.CartAdapter;
import es.ugr.dss.dssshop.util.Money;

public class CartActivity extends BaseActivity {
    private CartAdapter adapter; private TextView status;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved); setContentView(R.layout.activity_cart); insets(R.id.root);
        status=findViewById(R.id.txtStatus);
        RecyclerView list=findViewById(R.id.recyclerCart); list.setLayoutManager(new LinearLayoutManager(this));
        adapter=new CartAdapter(new CartAdapter.Action() {
            public void change(Long id,int delta) { try { shop().cart.change(id,delta); render(); } catch (IllegalStateException e) { message(e.getMessage()); } }
            public void remove(Long id) { try { shop().cart.remove(id); render(); } catch (IllegalStateException e) { message(e.getMessage()); } }
        }); list.setAdapter(adapter);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(v -> refresh());
        findViewById(R.id.btnCheckout).setOnClickListener(v -> {
            shop().checkout.resetCompleted(); startActivity(new Intent(this, CheckoutActivity.class));
        });
        findViewById(R.id.btnClear).setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.clear_cart).setNegativeButton(R.string.cancel,null)
                .setPositiveButton(R.string.clear_cart,(d,w) -> { shop().cart.clear(); render(); }).show());
    }
    @Override protected void onResume() { super.onResume(); render(); refresh(); }
    private void render() {
        adapter.submit(shop().cart.lines(),shop().cart.isLocked());
        ((TextView)findViewById(R.id.txtTotal)).setText(Money.format(shop().cart.total()));
        status.setText(shop().cart.count()==0 ? getString(R.string.cart_empty) :
                shop().cart.isLocked() ? getString(R.string.pending_cart) : "");
        findViewById(R.id.btnClear).setEnabled(shop().cart.count()>0 && !shop().cart.isLocked());
        findViewById(R.id.btnCheckout).setEnabled(shop().cart.canCheckout() || shop().checkout.hasPending());
    }
    private void refresh() {
        request(shop().api.products().getProducts(),(body,code,error) -> {
            findViewById(R.id.btnRetry).setVisibility(error==null ? View.GONE:View.VISIBLE);
            if (error != null) { status.setText(error); return; }
            if (body != null) { shop().cart.reconcile(body); render(); }
        });
    }
}
