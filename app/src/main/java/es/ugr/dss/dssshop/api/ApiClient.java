package es.ugr.dss.dssshop.api;
import es.ugr.dss.dssshop.BuildConfig;
import es.ugr.dss.dssshop.repository.SessionManager;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Executor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {
    private final OkHttpClient client;
    private final Retrofit retrofit;
    private final String baseUrl;
    private final Executor callbackExecutor;
    public ApiClient(SessionManager session) { this(session, BuildConfig.API_BASE_URL); }
    public ApiClient(SessionManager session, String baseUrl) {
        this(session, baseUrl, null);
    }
    public ApiClient(SessionManager session, String baseUrl, Executor callbackExecutor) {
        this.baseUrl = baseUrl;
        this.callbackExecutor = callbackExecutor;
        client = new OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS).callTimeout(25, TimeUnit.SECONDS)
                .retryOnConnectionFailure(false).addInterceptor(chain -> {
                    var builder = chain.request().newBuilder().header("Accept", "application/json");
                    String auth = session.authorization();
                    if (auth != null) builder.header("Authorization", auth);
                    var response = chain.proceed(builder.build());
                    if (response.isSuccessful() && response.code() != 204 && response.body() != null
                            && (response.body().contentType() == null
                            || !response.body().contentType().subtype().contains("json"))) {
                        response.close();
                        throw new java.net.ProtocolException("La API no devolvió JSON");
                    }
                    return response;
                }).build();
        retrofit = create(client);
    }
    private Retrofit create(OkHttpClient client) {
        var builder = new Retrofit.Builder().baseUrl(baseUrl).client(client)
                .addConverterFactory(GsonConverterFactory.create());
        if (callbackExecutor != null) builder.callbackExecutor(callbackExecutor);
        return builder.build();
    }
    public ProductApi products() { return retrofit.create(ProductApi.class); }
    public StoreApi stores() { return retrofit.create(StoreApi.class); }
    public OrderApi orders() { return retrofit.create(OrderApi.class); }
    public AuthApi login(String authorization) {
        // Mismo dispatcher, credencial candidata solo para esta verificación; no se persiste.
        return create(client.newBuilder().addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                .header("Authorization", authorization).build())).build()).create(AuthApi.class);
    }
    public int runningCalls() { return client.dispatcher().runningCallsCount() + client.dispatcher().queuedCallsCount(); }
    public void whenIdle(Runnable callback) { client.dispatcher().setIdleCallback(callback); }
    public String imageUrl(String path) {
        if (path == null || path.trim().isEmpty()) return null;
        var resolved = retrofit.baseUrl().resolve(path);
        return resolved == null ? null : resolved.toString();
    }
}
