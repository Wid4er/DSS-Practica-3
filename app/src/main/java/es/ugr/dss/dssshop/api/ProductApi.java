package es.ugr.dss.dssshop.api;
import es.ugr.dss.dssshop.model.Product;
import es.ugr.dss.dssshop.model.ApiModels.ProductInput;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.*;

public interface ProductApi {
    // Gson convierte un ARRAY JSON a List<Product>.
    @GET("api/products") Call<List<Product>> getProducts();
    @POST("api/products") Call<Product> create(@Body ProductInput product);
    @DELETE("api/products/{id}") Call<Void> delete(@Path("id") Long id);
}
