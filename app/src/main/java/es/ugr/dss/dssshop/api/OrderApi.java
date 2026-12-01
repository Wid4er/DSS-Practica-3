package es.ugr.dss.dssshop.api;
import es.ugr.dss.dssshop.model.ApiModels.*;
import retrofit2.Call;
import retrofit2.http.*;
public interface OrderApi {
    @POST("api/orders") Call<OrderResult> create(@Body OrderInput input);
    @GET("api/orders/by-request/{id}") Call<OrderResult> byRequest(@Path("id") String requestId);
    @GET("api/orders/{id}") Call<OrderResult> get(@Path("id") Long orderId);
}
