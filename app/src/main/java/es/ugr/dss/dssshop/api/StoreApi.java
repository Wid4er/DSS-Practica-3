package es.ugr.dss.dssshop.api;
import es.ugr.dss.dssshop.model.ApiModels.Store;
import java.util.List;
import retrofit2.Call;
import retrofit2.http.GET;
public interface StoreApi { @GET("api/stores") Call<List<Store>> getStores(); }
