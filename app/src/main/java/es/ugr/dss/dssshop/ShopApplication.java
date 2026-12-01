package es.ugr.dss.dssshop;
import android.app.Application;
import es.ugr.dss.dssshop.api.ApiClient;
import es.ugr.dss.dssshop.repository.*;

public class ShopApplication extends Application {
    public SessionManager session;
    public ApiClient api;
    public CartRepository cart;
    public CheckoutRepository checkout;
    @Override public void onCreate() {
        super.onCreate();
        session = new SessionManager(); api = new ApiClient(session);
        var preferences = getSharedPreferences("dssshop_local", MODE_PRIVATE);
        cart = new CartRepository(preferences);
        checkout = new CheckoutRepository(api, session, cart, preferences);
    }
    public void logout() { checkout.onLogout(); session.clear(); }
}
