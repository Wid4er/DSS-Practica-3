package es.ugr.dss.dssshop.repository;

import android.content.SharedPreferences;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import com.google.gson.Gson;
import es.ugr.dss.dssshop.api.ApiClient;
import es.ugr.dss.dssshop.model.ApiModels.*;
import es.ugr.dss.dssshop.util.Errors;
import java.util.ArrayList;
import java.util.UUID;
import retrofit2.*;

/** Mantiene el envío fuera de la Activity: una rotación no crea otro pedido. */
public class CheckoutRepository {
    public static class State {
        public final boolean busy;
        public final String message;
        public final OrderResult order;
        State(boolean busy, String message, OrderResult order) {
            this.busy = busy; this.message = message; this.order = order;
        }
    }
    private static class Pending {
        String owner;
        OrderInput input;
        Pending(String owner, OrderInput input) { this.owner = owner; this.input = input; }
    }
    private final MutableLiveData<State> state = new MutableLiveData<>(new State(false, "", null));
    private final ApiClient api;
    private final SessionManager session;
    private final CartRepository cart;
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();
    private Pending pending;
    private Call<OrderResult> call;
    public CheckoutRepository(ApiClient api, SessionManager session, CartRepository cart, SharedPreferences preferences) {
        this.api = api; this.session = session; this.cart = cart; this.preferences = preferences;
        try { pending = gson.fromJson(preferences.getString("pendingOrder", "null"), Pending.class); }
        catch (RuntimeException ignored) { pending = null; }
        if (pending != null && (pending.input == null || pending.input.requestId == null || pending.owner == null)) pending = null;
        cart.setLocked(pending != null);
        if (pending != null) state.setValue(new State(false, "Hay un pedido pendiente de comprobar. Inicia sesión y consulta su estado.", null));
    }
    public LiveData<State> state() { return state; }
    public boolean hasPending() { return pending != null; }
    public void resetCompleted() {
        if (pending == null) state.setValue(new State(false, "", null));
    }
    public void confirm() {
        if (state.getValue().busy) return;
        if (!session.isLoggedIn()) { state.setValue(new State(false, "Inicia sesión para confirmar el pedido.", null)); return; }
        if (pending != null && !session.username().equals(pending.owner)) {
            state.setValue(new State(false, "El pedido pendiente pertenece a otra sesión. Accede con la cuenta que lo envió.", null)); return;
        }
        if (pending == null) {
            if (!cart.canCheckout()) { state.setValue(new State(false, "Revisa el carrito y sus productos disponibles.", null)); return; }
            var items = new ArrayList<OrderItem>();
            for (var line : cart.lines()) items.add(new OrderItem(line.getProduct().getId(), line.getQuantity()));
            pending = new Pending(session.username(), new OrderInput(UUID.randomUUID().toString(), items));
            // commit escribe la clave ANTES de enviar; no se guardan credenciales.
            if (!preferences.edit().putString("pendingOrder", gson.toJson(pending)).commit()) {
                pending = null; state.setValue(new State(false, "No se pudo guardar el estado del pedido. Inténtalo de nuevo.", null)); return;
            }
            cart.setLocked(true);
            send();
        } else recover();
    }
    private void recover() {
        state.setValue(new State(true, "Comprobando si el servidor ya registró el pedido…", null));
        execute(api.orders().byRequest(pending.input.requestId), true);
    }
    private void send() {
        state.setValue(new State(true, "Registrando pedido…", null));
        execute(api.orders().create(pending.input), false);
    }
    private void execute(Call<OrderResult> request, boolean recovering) {
        call = request;
        request.enqueue(new Callback<OrderResult>() {
            @Override public void onResponse(Call<OrderResult> current, Response<OrderResult> response) {
                if (current != call || current.isCanceled()) return;
                if (recovering && response.code() == 404) { send(); return; }
                if (response.isSuccessful() && response.body() != null && pending != null
                        && response.body().isConfirmed(pending.input.requestId)) {
                    OrderResult confirmed = response.body();
                    if (!cart.completeConfirmedOrder()) {
                        state.setValue(new State(false, "El servidor confirmó el pedido, pero falta guardar el estado local. Comprueba de nuevo para terminar sin duplicarlo.", null));
                        return;
                    }
                    pending = null;
                    state.setValue(new State(false, "Pedido confirmado por el servidor.", confirmed));
                } else {
                    if (!recovering && (response.code() == 400 || response.code() == 404 || response.code() == 403)) {
                        if (preferences.edit().remove("pendingOrder").commit()) { pending = null; cart.setLocked(false); }
                    }
                    if (response.code() == 401) session.clear();
                    state.setValue(new State(false, Errors.http(response.code())
                            + (pending != null ? " El carrito se conserva. Pulsa Comprobar / reintentar para verificar el estado." : " El carrito se conserva."), null));
                }
            }
            @Override public void onFailure(Call<OrderResult> current, Throwable error) {
                if (current != call || current.isCanceled()) return;
                state.setValue(new State(false, "No se conoce todavía el resultado del pedido. El carrito se conserva; comprueba su estado antes de repetir.", null));
            }
        });
    }
    public void onLogout() {
        if (call != null) call.cancel();
        if (pending != null) state.setValue(new State(false, "Pedido pendiente de comprobar cuando vuelvas a iniciar sesión.", null));
    }
}
