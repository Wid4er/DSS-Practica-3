package es.ugr.dss.dssshop.ui;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import es.ugr.dss.dssshop.MainActivity;
import es.ugr.dss.dssshop.R;
import es.ugr.dss.dssshop.repository.CheckoutRepository;
import es.ugr.dss.dssshop.util.Money;

public class CheckoutActivity extends BaseActivity {
    private Button confirm,login; private TextView summary,status; private CheckoutRepository.State current;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved); setContentView(R.layout.activity_checkout); insets(R.id.root);
        confirm=findViewById(R.id.btnConfirm); login=findViewById(R.id.btnLogin);
        summary=findViewById(R.id.txtSummary); status=findViewById(R.id.txtStatus);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        login.setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
        confirm.setOnClickListener(v -> {
            if(current!=null && current.order!=null) {
                startActivity(new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); finish();
            } else shop().checkout.confirm();
        });
        // LiveData entrega el estado a la nueva Activity tras rotar sin repetir el envío.
        shop().checkout.state().observe(this,state -> { current=state; render(); });
    }
    @Override protected void onResume() { super.onResume(); render(); }
    private void render() {
        if(current==null) return;
        StringBuilder lines=new StringBuilder();
        for(var line:shop().cart.lines()) lines.append(line.getQuantity()).append(" × ")
                .append(line.getProduct().getName()).append("    ").append(Money.format(line.getSubtotal())).append("\n\n");
        if(current.order!=null) summary.setText(getString(R.string.order_confirmed,current.order.orderId,Money.format(current.order.total)));
        else { lines.append(getString(R.string.total)).append(": ").append(Money.format(shop().cart.total())); summary.setText(lines.toString()); }
        status.setText(current.message); findViewById(R.id.progress).setVisibility(current.busy?View.VISIBLE:View.GONE);
        login.setVisibility(shop().session.isLoggedIn() || current.order!=null ? View.GONE:View.VISIBLE);
        confirm.setText(current.order!=null ? R.string.return_catalogue:shop().checkout.hasPending()?R.string.check_retry:R.string.checkout);
        confirm.setEnabled(!current.busy && (current.order!=null || shop().session.isLoggedIn() && (shop().cart.canCheckout() || shop().checkout.hasPending())));
    }
}
