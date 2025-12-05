package pt.ubi.pdm.security.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface ProcivApi {

    @GET("Ocorrencias_Base/FeatureServer/0/query")
    Call<ResponseBody> getOcorrencias(
            @Query("where") String where,
            @Query("outFields") String outFields,
            @Query("f") String format
    );
}
