package pt.ubi.pdm.security.api;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import pt.ubi.pdm.security.model.Ocorrencia;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

/**
 * Cliente Retrofit para obter ocorrencias PROCIV/ArcGIS em formato GeoJSON.
 */
public class DadosGovApiService {

    private static final String DEFAULT_BASE_URL = "https://prociv-agserver.geomai.mai.gov.pt/arcgis/rest/services/";

    public interface OcorrenciasCallback {
        void onSucesso(List<Ocorrencia> lista);

        void onErro(Throwable t);
    }

    private final ProcivApi api;
    private final Gson gson = new Gson();

    public DadosGovApiService(Context context) {
        this(context, DEFAULT_BASE_URL);
    }

    public DadosGovApiService(Context context, String baseUrl) {
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(message -> Log.d("ProcivApi", message));
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .build();

        this.api = retrofit.create(ProcivApi.class);
    }

    public void fetchOcorrencias(OcorrenciasCallback callback) {
        Call<ResponseBody> call = api.getOcorrencias("1=1", "*", "geojson");
        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!response.isSuccessful()) {
                    callback.onErro(new RuntimeException("HTTP " + response.code()));
                    return;
                }
                ResponseBody body = response.body();
                if (body == null) {
                    callback.onErro(new RuntimeException("Resposta vazia"));
                    return;
                }
                try {
                    String json = body.string();
                    Log.d("ProcivApi", "GeoJSON recebido (" + json.length() + " chars)");
                    List<Ocorrencia> lista = parseGeoJson(json);
                    callback.onSucesso(lista);
                } catch (Exception e) {
                    callback.onErro(e);
                } finally {
                    body.close();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                callback.onErro(t);
            }
        });
    }

    private List<Ocorrencia> parseGeoJson(String jsonString) throws Exception {
        List<Ocorrencia> ocorrencias = new ArrayList<>();

        JsonObject jsonObject = JsonParser.parseString(jsonString).getAsJsonObject();
        if (!jsonObject.has("features") || !jsonObject.get("features").isJsonArray()) {
            Log.w("ProcivApi", "GeoJSON sem array 'features'");
            return ocorrencias;
        }

        JsonArray features = jsonObject.getAsJsonArray("features");
        Log.d("ProcivApi", "Features encontradas: " + features.size());
        for (JsonElement element : features) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject feature = element.getAsJsonObject();
            JsonObject geometry = feature.has("geometry") && feature.get("geometry").isJsonObject()
                    ? feature.getAsJsonObject("geometry") : null;
            JsonObject properties = feature.has("properties") && feature.get("properties").isJsonObject()
                    ? feature.getAsJsonObject("properties") : null;

            Ocorrencia oc = new Ocorrencia();
            Map<String, String> extras = new HashMap<>();

            if (geometry != null && geometry.has("coordinates") && geometry.get("coordinates").isJsonArray()) {
                JsonArray coordinates = geometry.getAsJsonArray("coordinates");
                if (coordinates.size() >= 2) {
                    oc.setLongitude(coordinates.get(0).getAsDouble());
                    oc.setLatitude(coordinates.get(1).getAsDouble());
                }
            }

            if (properties != null) {
                for (Map.Entry<String, JsonElement> entry : properties.entrySet()) {
                    String key = entry.getKey();
                    JsonElement value = entry.getValue();
                    if (value == null || value.isJsonNull()) {
                        continue;
                    }
                    String asString = toStringValue(value);
                    mapKnownFields(key, asString, oc, extras);
                }
            }

            if (!extras.isEmpty()) {
                oc.setCamposExtras(extras);
            }

            if (oc.getLatitude() != null && oc.getLongitude() != null) {
                ocorrencias.add(oc);
            }
        }

        return ocorrencias;
    }

    private void mapKnownFields(String key, String value, Ocorrencia oc, Map<String, String> extras) {
        String normalized = key.toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "objectid":
                oc.setObjectId(value);
                break;
            case "natureza":
                oc.setNatureza(value);
                break;
            case "distrito":
                oc.setDistrito(value);
                break;
            case "concelho":
                oc.setConcelho(value);
                break;
            case "freguesia":
                oc.setFreguesia(value);
                break;
            case "estadoocorrencia":
            case "estado":
                oc.setEstadoOcorrencia(value);
                oc.setEstado(value);
                break;
            case "dataocorrencia":
            case "datahora":
            case "data":
                oc.setDataOcorrencia(value);
                oc.setData(value);
                break;
            case "horaocorrencia":
            case "hora":
                oc.setHoraOcorrencia(value);
                break;
            case "meiosterrestres":
                oc.setMeiosTerrestres(value);
                break;
            case "meiosaereos":
                oc.setMeiosAereos(value);
                break;
            case "operacionaisterrestres":
                oc.setOperacionaisTerrestres(value);
                break;
            case "operacionaisaereos":
                oc.setOperacionaisAereos(value);
                break;
            case "local":
                oc.setLocal(value);
                break;
            case "tipo":
                oc.setTipo(value);
                break;
            case "descricao":
                oc.setDescricao(value);
                break;
            default:
                extras.put(key, value);
        }
    }

    private String toStringValue(JsonElement element) {
        try {
            if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
                return String.valueOf(element.getAsLong());
            }
            return element.getAsString();
        } catch (Exception e) {
            return element.toString();
        }
    }
}
