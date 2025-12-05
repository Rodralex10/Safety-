package pt.ubi.pdm.security.api;

import android.util.Log;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SupabaseAuthService {

    public interface AuthCallback {
        void onSuccess(AuthSession session);

        void onError(Throwable t);
    }

    private final SupabaseAuthApi api;

    public SupabaseAuthService() {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(message -> Log.d("SupabaseAuth", message));
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(SupabaseConfig.SUPABASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build();

        api = retrofit.create(SupabaseAuthApi.class);
    }

    public void login(String email, String password, AuthCallback callback) {
        Call<ResponseBody> call = api.login("password", new LoginRequest(email, password));
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!response.isSuccessful()) {
                    callback.onError(new RuntimeException("HTTP " + response.code()));
                    return;
                }
                ResponseBody body = response.body();
                if (body == null) {
                    callback.onError(new RuntimeException("Resposta vazia"));
                    return;
                }
                try {
                    String json = body.string();
                    AuthSession session = parseSession(json);
                    callback.onSuccess(session);
                } catch (Exception e) {
                    callback.onError(e);
                } finally {
                    body.close();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                callback.onError(t);
            }
        });
    }

    public void signup(String email, String password, AuthCallback callback) {
        Call<ResponseBody> call = api.signup(new SignupRequest(email, password));
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!response.isSuccessful()) {
                    callback.onError(new RuntimeException("HTTP " + response.code()));
                    return;
                }
                ResponseBody body = response.body();
                if (body == null) {
                    callback.onError(new RuntimeException("Resposta vazia"));
                    return;
                }
                try {
                    String json = body.string();
                    AuthSession session = parseSession(json);
                    callback.onSuccess(session);
                } catch (Exception e) {
                    callback.onError(e);
                } finally {
                    body.close();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                callback.onError(t);
            }
        });
    }

    private AuthSession parseSession(String json) {
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        AuthSession session = new AuthSession();
        if (obj.has("access_token")) session.setAccessToken(obj.get("access_token").getAsString());
        if (obj.has("refresh_token")) session.setRefreshToken(obj.get("refresh_token").getAsString());
        if (obj.has("token_type")) session.setTokenType(obj.get("token_type").getAsString());
        if (obj.has("expires_in")) session.setExpiresIn(obj.get("expires_in").getAsLong());
        if (obj.has("user") && obj.get("user").isJsonObject()) {
            JsonObject user = obj.getAsJsonObject("user");
            if (user.has("id")) {
                session.setUserId(user.get("id").getAsString());
            }
        }
        return session;
    }
}
