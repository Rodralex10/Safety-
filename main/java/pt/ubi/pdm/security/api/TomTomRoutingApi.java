package pt.ubi.pdm.security.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface TomTomRoutingApi {
    @GET("routing/1/calculateRoute/{start}:{end}/json")
    Call<ResponseBody> calculateRoute(
            @Path("start") String start,   // "lat,lon"
            @Path("end") String end,       // "lat,lon"
            @Query("key") String apiKey,
            @Query("traffic") boolean traffic,
            @Query("avoidAreas") String avoidAreas
    );
}
