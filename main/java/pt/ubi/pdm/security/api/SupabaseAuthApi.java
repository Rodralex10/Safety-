package pt.ubi.pdm.security.api;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Query;

public interface SupabaseAuthApi {

    @Headers({
            "Content-Type: application/json",
            "Accept: application/json",
            "apikey: " + SupabaseConfig.SUPABASE_ANON_KEY,
            "Authorization: Bearer " + SupabaseConfig.SUPABASE_ANON_KEY
    })
    @POST("auth/v1/token")
    Call<ResponseBody> login(@Query("grant_type") String grantType, @Body LoginRequest body);

    @Headers({
            "Content-Type: application/json",
            "Accept: application/json",
            "apikey: " + SupabaseConfig.SUPABASE_ANON_KEY,
            "Authorization: Bearer " + SupabaseConfig.SUPABASE_ANON_KEY
    })
    @POST("auth/v1/signup")
    Call<ResponseBody> signup(@Body SignupRequest body);
}
