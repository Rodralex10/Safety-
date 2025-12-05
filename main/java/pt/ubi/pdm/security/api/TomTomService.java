package pt.ubi.pdm.security.api;

import android.util.Log;

import com.google.android.gms.maps.model.LatLng;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import okhttp3.logging.HttpLoggingInterceptor;
import pt.ubi.pdm.security.model.Ocorrencia;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class TomTomService {

    private static final String BASE_URL = "https://api.tomtom.com/";
    private static final double AVOID_DELTA = 0.005; // ~500m

    public interface RouteCallback {
        void onSuccess(List<LatLng> points);
        void onError(Throwable t);
    }

    public interface IncidentsCallback {
        void onSuccess(List<Ocorrencia> incidentes);
        void onError(Throwable t);
    }

    private final TomTomRoutingApi routingApi;
    private final TomTomTrafficApi trafficApi;
    private final String apiKey;

    public TomTomService(String apiKey) {
        this.apiKey = apiKey;
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(message -> Log.d("TomTomApi", message));
        logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .client(client)
                .build();

        routingApi = retrofit.create(TomTomRoutingApi.class);
        trafficApi = retrofit.create(TomTomTrafficApi.class);
    }

    public void getSafeRoute(LatLng start, LatLng end, List<Ocorrencia> ocorrencias, RouteCallback callback) {
        if (start == null || end == null) {
            callback.onError(new IllegalArgumentException("Pontos invalidos"));
            return;
        }
        if (apiKey == null || apiKey.isEmpty()) {
            callback.onError(new IllegalArgumentException("API key TomTom ausente"));
            return;
        }
        String startStr = start.latitude + "," + start.longitude;
        String endStr = end.latitude + "," + end.longitude;
        String avoidAreas = buildAvoidAreas(ocorrencias);

        Call<ResponseBody> call = routingApi.calculateRoute(
                startStr,
                endStr,
                apiKey,
                true,
                avoidAreas
        );

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(new RuntimeException("HTTP " + response.code()));
                    return;
                }
                try {
                    String json = response.body().string();
                    List<LatLng> points = parseRoute(json);
                    callback.onSuccess(points);
                } catch (Exception e) {
                    callback.onError(e);
                } finally {
                    response.body().close();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                callback.onError(t);
            }
        });
    }

    private String buildAvoidAreas(List<Ocorrencia> ocorrencias) {
        if (ocorrencias == null || ocorrencias.isEmpty()) {
            return null;
        }
        List<String> boxes = new ArrayList<>();
        for (Ocorrencia oc : ocorrencias) {
            if (oc == null || oc.getLatitude() == null || oc.getLongitude() == null) continue;
            double lat = oc.getLatitude();
            double lon = oc.getLongitude();
            double south = lat - AVOID_DELTA;
            double west = lon - AVOID_DELTA;
            double north = lat + AVOID_DELTA;
            double east = lon + AVOID_DELTA;
            boxes.add(south + "," + west + ":" + north + "," + east);
        }
        if (boxes.isEmpty()) return null;
        return String.join(":", boxes);
    }

    private List<LatLng> parseRoute(String json) {
        List<LatLng> points = new ArrayList<>();
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("routes") || !root.get("routes").isJsonArray()) return points;
        JsonArray routes = root.getAsJsonArray("routes");
        if (routes.size() == 0) return points;
        JsonObject route = routes.get(0).getAsJsonObject();
        if (!route.has("legs") || !route.get("legs").isJsonArray()) return points;
        JsonArray legs = route.getAsJsonArray("legs");
        if (legs.size() == 0) return points;
        JsonObject leg = legs.get(0).getAsJsonObject();
        if (!leg.has("points") || !leg.get("points").isJsonArray()) return points;
        JsonArray coords = leg.getAsJsonArray("points");
        for (JsonElement el : coords) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();
            if (obj.has("latitude") && obj.has("longitude")) {
                points.add(new LatLng(obj.get("latitude").getAsDouble(), obj.get("longitude").getAsDouble()));
            }
        }
        return points;
    }

    public void getIncidentsForPortugal(IncidentsCallback callback) {
        if (apiKey == null || apiKey.isEmpty()) {
            callback.onError(new IllegalArgumentException("API key TomTom ausente"));
            return;
        }
        String bbox = "-9.6,36.8,-6.0,42.3";
        Call<ResponseBody> call = trafficApi.getIncidents(
                apiKey,
                bbox,
                "geometry,properties",
                "pt-PT",
                "current"
        );

        call.enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    callback.onError(new RuntimeException("HTTP " + response.code()));
                    return;
                }
                try {
                    String json = response.body().string();
                    List<Ocorrencia> lista = parseIncidents(json);
                    callback.onSuccess(lista);
                } catch (Exception e) {
                    callback.onError(e);
                } finally {
                    response.body().close();
                }
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                callback.onError(t);
            }
        });
    }

    private List<Ocorrencia> parseIncidents(String json) {
        List<Ocorrencia> list = new ArrayList<>();
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (!root.has("incidents") || !root.get("incidents").isJsonArray()) return list;
        JsonArray incidents = root.getAsJsonArray("incidents");
        for (JsonElement el : incidents) {
            if (!el.isJsonObject()) continue;
            JsonObject obj = el.getAsJsonObject();
            Ocorrencia oc = new Ocorrencia();

            // geometry -> coordinates: [lon, lat]
            if (obj.has("geometry") && obj.get("geometry").isJsonObject()) {
                JsonObject geom = obj.getAsJsonObject("geometry");
                if (geom.has("coordinates") && geom.get("coordinates").isJsonArray()) {
                    JsonArray coords = geom.getAsJsonArray("coordinates");
                    if (coords.size() >= 2) {
                        oc.setLongitude(coords.get(0).getAsDouble());
                        oc.setLatitude(coords.get(1).getAsDouble());
                    }
                }
            }

            Map<String, String> extras = new HashMap<>();
            if (obj.has("properties") && obj.get("properties").isJsonObject()) {
                JsonObject props = obj.getAsJsonObject("properties");
                for (Map.Entry<String, JsonElement> entry : props.entrySet()) {
                    String key = entry.getKey();
                    JsonElement value = entry.getValue();
                    if (value == null || value.isJsonNull()) continue;
                    String valStr = toStringValue(value);
                    extras.put(key, valStr);
                    switch (key) {
                        case "incidentCategory":
                        case "description":
                        case "eventDescription":
                            oc.setDescricao(valStr);
                            break;
                        case "startTime":
                        case "endTime":
                            oc.setData(valStr);
                            break;
                        case "magnitudeOfDelay":
                            oc.setEstado(valStr);
                            break;
                        case "type":
                        case "incidentType":
                            oc.setNatureza(valStr);
                            break;
                        default:
                            break;
                    }
                }
            }
            if (!extras.isEmpty()) {
                oc.setCamposExtras(extras);
            }
            if (oc.getLatitude() != null && oc.getLongitude() != null) {
                list.add(oc);
            }
        }
        return list;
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
