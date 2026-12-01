package es.ugr.dss.dssshop.ui;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.recyclerview.widget.*;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.adapter.ProductAdapter;
import es.ugr.dss.dssshop.model.ApiModels.ProductInput;
import es.ugr.dss.dssshop.model.Product;
import java.math.BigDecimal;

public class AdminActivity extends BaseActivity {
    private EditText name,price,image; private TextView status; private Button create; private ProductAdapter adapter;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved); setContentView(R.layout.activity_admin); insets(R.id.root);
        if(getResources().getConfiguration().orientation==android.content.res.Configuration.ORIENTATION_LANDSCAPE) findViewById(R.id.txtAdminTitle).setVisibility(View.GONE);
        name=findViewById(R.id.txtName); price=findViewById(R.id.txtPrice); image=findViewById(R.id.txtImageUrl);
        status=findViewById(R.id.txtStatus); create=findViewById(R.id.btnCreate);
        RecyclerView list=findViewById(R.id.recyclerProducts); list.setLayoutManager(new LinearLayoutManager(this));
        adapter=new ProductAdapter(shop().api,true,this::confirmDelete); list.setAdapter(adapter);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnRetry).setOnClickListener(v -> refresh()); create.setOnClickListener(v -> create());
    }
    @Override protected void onResume() {
        super.onResume();
        if(!shop().session.isAdmin()) { message(getString(R.string.admin_denied)); finish(); return; }
        refresh();
    }
    private void showStatus(String message) { status.setText(message); status.setVisibility(message.isEmpty()?View.GONE:View.VISIBLE); }
    private void showStatus(int resource) { showStatus(getString(resource)); }
    private void refresh() { refresh(false); }
    private void refresh(boolean preserveMessage) {
        request(shop().api.products().getProducts(),(body,code,error) -> {
            if(error!=null || body==null) showStatus(error==null?getString(R.string.invalid_response):error);
            else { adapter.submit(body); if(!preserveMessage) showStatus(""); }
            findViewById(R.id.btnRetry).setVisibility(error==null?View.GONE:View.VISIBLE);
        });
    }
    private void create() {
        BigDecimal amount;
        try {
            amount=new BigDecimal(price.getText().toString().trim().replace(',','.'));
            if(amount.signum()<=0 || amount.scale()>2 || amount.compareTo(new BigDecimal("99999999.99"))>0
                    || name.getText().toString().trim().isEmpty()) throw new NumberFormatException();
        } catch(NumberFormatException e) { showStatus(R.string.invalid_product); return; }
        String url=image.getText().toString().trim();
        create.setEnabled(false);
        request(shop().api.products().create(new ProductInput(name.getText().toString().trim(),amount,url.isEmpty()?null:url)),(body,code,error) -> {
            create.setEnabled(true);
            if(error!=null || body==null) { showStatus(error==null?getString(R.string.invalid_response):error); return; }
            name.setText(""); price.setText(""); image.setText(""); showStatus(R.string.created); refresh(true);
        });
    }
    private void confirmDelete(Product p) {
        new MaterialAlertDialogBuilder(this).setTitle(R.string.delete_title).setMessage(getString(R.string.delete_message,p.getName()))
                .setNegativeButton(R.string.cancel,null).setPositiveButton(R.string.delete,(dialog,which) -> {
                    request(shop().api.products().delete(p.getId()),(body,code,error) -> {
                        showStatus(error==null?getString(R.string.deleted):error); refresh(true);
                    });
                }).show();
    }
}
