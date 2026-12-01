package es.ugr.dss.dssshop.ui;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import es.ugr.dss.dssshop.ShopApplication;
import es.ugr.dss.dssshop.util.Errors;
import java.util.ArrayList;
import java.util.List;
import retrofit2.*;

public abstract class BaseActivity extends AppCompatActivity {
    private final List<Call<?>> calls = new ArrayList<>();
    protected ShopApplication shop() { return (ShopApplication) getApplication(); }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowCompat.getInsetsController(getWindow(),getWindow().getDecorView()).setAppearanceLightNavigationBars(true);
    }
    protected void insets(int rootId) {
        View root = findViewById(rootId);
        int left = root.getPaddingLeft(), top = root.getPaddingTop(), right = root.getPaddingRight(), bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            var bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(left + bars.left, top + bars.top, right + bars.right, bottom + bars.bottom);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(root);
    }
    protected void message(String text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
    public interface Result<T> { void complete(T body, int status, String error); }
    protected <T> void request(Call<T> call, Result<T> result) {
        calls.add(call);
        call.enqueue(new Callback<T>() {
            @Override public void onResponse(Call<T> current, Response<T> response) {
                calls.remove(current);
                if (current.isCanceled() || isFinishing() || isDestroyed()) return;
                if (response.code() == 401) {
                    android.util.Log.i("DSSShopAuth", "Sesión invalidada por HTTP 401 en " + current.request().url().encodedPath());
                    shop().logout();
                }
                result.complete(response.body(), response.code(), response.isSuccessful() ? null : Errors.http(response.code()));
            }
            @Override public void onFailure(Call<T> current, Throwable error) {
                calls.remove(current);
                if (!current.isCanceled() && !isFinishing() && !isDestroyed()) result.complete(null, 0, Errors.failure(error));
            }
        });
    }
    @Override protected void onDestroy() {
        for (Call<?> call : calls) call.cancel(); calls.clear();
        super.onDestroy();
    }
}
