package es.ugr.dss.dssshop.api;
import es.ugr.dss.dssshop.model.ApiModels.Identity;
import retrofit2.Call;
import retrofit2.http.GET;
public interface AuthApi { @GET("api/auth/me") Call<Identity> me(); }
