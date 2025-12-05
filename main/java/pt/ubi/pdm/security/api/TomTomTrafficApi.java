package pt.ubi.pdm.security.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface TomTomTrafficApi {

    @GET("traffic/services/5/incidentDetails")
    Call<ResponseBody> getIncidents(
            @Query("key") String apiKey,
            @Query("bbox") String bbox,         // "west,south,east,north"
            @Query("fields") String fields,     // e.g., "geometry,properties"
            @Query("language") String language, // e.g., "pt-PT"
            @Query("timeValidityFilter") String timeValidityFilter // e.g., "current"
    );
}
