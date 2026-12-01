package es.ugr.dss.dssshop.ui;
import android.os.Bundle;
import android.widget.*;
import es.ugr.dss.dssshop.R;
import okhttp3.Credentials;
import java.nio.charset.StandardCharsets;

public class LoginActivity extends BaseActivity {
    private EditText username,password; private TextView status; private Button login;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved); setContentView(R.layout.activity_login); insets(R.id.root);
        username=findViewById(R.id.txtUsername); password=findViewById(R.id.txtPassword);
        status=findViewById(R.id.txtStatus); login=findViewById(R.id.btnLogin);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish()); login.setOnClickListener(v -> login());
    }
    private void login() {
        String name=username.getText().toString().trim(), secret=password.getText().toString();
        if(name.isEmpty() || secret.isEmpty()) { status.setText(R.string.login_invalid); return; }
        String auth=Credentials.basic(name,secret,StandardCharsets.UTF_8);
        password.setText(""); login.setEnabled(false); status.setText(R.string.loading);
        request(shop().api.login(auth).me(),(identity,code,error) -> {
            login.setEnabled(true);
            if(error!=null || identity==null || identity.username==null || identity.roles==null) {
                status.setText(error==null ? getString(R.string.invalid_response):error); return;
            }
            shop().session.open(identity,auth); message(getString(R.string.login_success)); finish();
        });
    }
    @Override protected void onStop() { password.setText(""); super.onStop(); }
}
