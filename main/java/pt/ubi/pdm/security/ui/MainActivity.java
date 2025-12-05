package pt.ubi.pdm.security.ui;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import pt.ubi.pdm.security.R;
import pt.ubi.pdm.security.BuildConfig;
import pt.ubi.pdm.security.api.DadosGovApiService;
import pt.ubi.pdm.security.api.TomTomService;
import pt.ubi.pdm.security.auth.SessionManager;
import pt.ubi.pdm.security.databinding.ActivityMainBinding;
import pt.ubi.pdm.security.model.Ocorrencia;

/**
 * Ecrã principal com Google Maps e integrações de localização e ocorrências.
 */
public class MainActivity extends AppCompatActivity implements OnMapReadyCallback {

    private static final float DEFAULT_ZOOM = 15f;
    private static final String PREF_LAST_LAT = "pref_last_lat";
    private static final String PREF_LAST_LNG = "pref_last_lng";

    private ActivityMainBinding binding;
    private GoogleMap googleMap;
    private FusedLocationProviderClient fusedLocationClient;
    private SharedPreferences prefs;
    private final CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
    private DadosGovApiService dadosGovApiService;
    private TomTomService tomTomService;
    private SessionManager sessionManager;
    private List<Ocorrencia> listaOcorrenciasProciv;
    private List<Ocorrencia> listaOcorrenciasTomTom;
    private Location currentUserLocation;
    private Polyline currentRoutePolyline;
    private List<LatLng> currentRoutePoints;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean fine = Boolean.TRUE.equals(result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false));
                boolean coarse = Boolean.TRUE.equals(result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false));
                if (fine || coarse) {
                    enableMyLocation();
                    fetchAndShowCurrentLocation(true);
                } else {
                    showPermissionRationale();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            navigateToLogin();
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        dadosGovApiService = new DadosGovApiService(getApplicationContext());
        tomTomService = new TomTomService(BuildConfig.TOMTOM_API_KEY);

        setupToolbar();
        setupMapFragment();
        binding.fabRecenter.setEnabled(false);
        setupMyLocationButton();
        showLastKnownFromStorage();
    }

    private void setupToolbar() {
        setSupportActionBar(binding.topAppBar);
        binding.topAppBar.setNavigationIcon(null);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_logout) {
            sessionManager.clearSession();
            navigateToLogin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void setupMapFragment() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Toast.makeText(this, "Erro a inicializar o mapa", Toast.LENGTH_LONG).show();
        }
    }

    private void setupMyLocationButton() {
        binding.fabRecenter.setOnClickListener(v -> {
            if (hasLocationPermission()) {
                fetchAndShowCurrentLocation(true);
            } else {
                requestLocationPermission();
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        this.googleMap = map;
        binding.fabRecenter.setEnabled(true);
        googleMap.getUiSettings().setZoomControlsEnabled(true);
        googleMap.getUiSettings().setMyLocationButtonEnabled(false);
        googleMap.getUiSettings().setCompassEnabled(true);
        googleMap.getUiSettings().setRotateGesturesEnabled(true);
        googleMap.setMapType(GoogleMap.MAP_TYPE_NORMAL);
        googleMap.setTrafficEnabled(true);

        googleMap.setOnMarkerClickListener(marker -> {
            Object tag = marker.getTag();
            if (tag instanceof Ocorrencia) {
                mostrarDialogOcorrencia((Ocorrencia) tag);
                return true;
            }
            return false;
        });

        if (hasLocationPermission()) {
            enableMyLocation();
            fetchAndShowCurrentLocation(false);
        } else {
            requestLocationPermission();
        }

        if (!hasStoredLocation()) {
            LatLng portugalCenter = new LatLng(39.5, -8.0);
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(portugalCenter, 6.5f));
        }

        carregarOcorrenciasNoMapa();
        carregarIncidentesTomTom();
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestLocationPermission() {
        permissionLauncher.launch(new String[]{
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
        });
    }

    private void enableMyLocation() {
        if (googleMap == null) {
            return;
        }
        if (!hasLocationPermission()) {
            return;
        }
        try {
            googleMap.setMyLocationEnabled(true);
        } catch (SecurityException se) {
            updateStatusMessage(getString(R.string.enable_location));
        }
    }

    private void fetchAndShowCurrentLocation(boolean animate) {
        if (!hasLocationPermission()) {
            updateStatusMessage(getString(R.string.enable_location));
            return;
        }
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellationTokenSource.getToken())
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        handleLocation(location, animate);
                    } else {
                        updateStatusMessage(getString(R.string.location_unavailable));
                    }
                })
                .addOnFailureListener(e -> {
                    updateStatusMessage(getString(R.string.location_unavailable));
                });
    }

    private void handleLocation(@NonNull Location location, boolean animate) {
        currentUserLocation = location;
        LatLng latLng = new LatLng(location.getLatitude(), location.getLongitude());
        saveLastLocation(latLng);
        updateStatusWithLocation(location);
        if (googleMap != null) {
            if (animate) {
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(latLng, DEFAULT_ZOOM));
            } else {
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(latLng, DEFAULT_ZOOM));
            }
        }
    }

    private void saveLastLocation(@NonNull LatLng latLng) {
        prefs.edit()
                .putFloat(PREF_LAST_LAT, (float) latLng.latitude)
                .putFloat(PREF_LAST_LNG, (float) latLng.longitude)
                .apply();
    }

    private void showLastKnownFromStorage() {
        float lat = prefs.getFloat(PREF_LAST_LAT, Float.MIN_VALUE);
        float lng = prefs.getFloat(PREF_LAST_LNG, Float.MIN_VALUE);
        if (lat != Float.MIN_VALUE && lng != Float.MIN_VALUE) {
            updateStatusWithLatLng(lat, lng);
        } else {
            updateStatusMessage(getString(R.string.waiting_gps));
        }
    }

    private boolean hasStoredLocation() {
        float lat = prefs.getFloat(PREF_LAST_LAT, Float.MIN_VALUE);
        float lng = prefs.getFloat(PREF_LAST_LNG, Float.MIN_VALUE);
        return lat != Float.MIN_VALUE && lng != Float.MIN_VALUE;
    }

    private void updateStatusMessage(String message) {
        binding.txtStatus.setText(message);
    }

    private void updateStatusWithLocation(@NonNull Location location) {
        double lat = location.getLatitude();
        double lng = location.getLongitude();
        updateStatusWithLatLng(lat, lng);
    }

    private void updateStatusWithLatLng(double lat, double lng) {
        String text = String.format(Locale.US, "Lat %.4f, Lon %.4f", lat, lng);
        binding.txtStatus.setText(text);
    }

    private void updateStatusWithOcorrencias(int count) {
        binding.txtStatus.setText("Ocorrencias: " + count);
    }

    private void showPermissionRationale() {
        Snackbar.make(binding.getRoot(), R.string.permission_rationale, Snackbar.LENGTH_INDEFINITE)
                .setAction(R.string.open_settings, v -> openAppSettings())
                .show();
    }

    private void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", getPackageName(), null);
        intent.setData(uri);
        startActivity(intent);
    }

    private void carregarOcorrenciasNoMapa() {
        if (dadosGovApiService == null) {
            return;
        }
        updateStatusMessage("A carregar ocorrencias...");
        dadosGovApiService.fetchOcorrencias(new DadosGovApiService.OcorrenciasCallback() {
            @Override
            public void onSucesso(List<Ocorrencia> lista) {
                runOnUiThread(() -> {
                    listaOcorrenciasProciv = lista;
                    updateStatusWithOcorrencias(lista.size());
                    redrawAllMarkers();
                });
            }

            @Override
            public void onErro(Throwable t) {
                runOnUiThread(() -> {
                    updateStatusMessage("Erro ao obter ocorrencias");
                    Toast.makeText(MainActivity.this, "Erro: " + (t != null ? t.getMessage() : "desconhecido"), Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void carregarIncidentesTomTom() {
        if (tomTomService == null) return;
        tomTomService.getIncidentsForPortugal(new TomTomService.IncidentsCallback() {
            @Override
            public void onSuccess(List<Ocorrencia> incidentes) {
                runOnUiThread(() -> {
                    listaOcorrenciasTomTom = incidentes;
                    redrawAllMarkers();
                });
            }

            @Override
            public void onError(Throwable t) {
                // opcional: manter silêncio ou log
            }
        });
    }

    private void redrawAllMarkers() {
        if (googleMap == null) return;
        googleMap.clear();
        if (listaOcorrenciasProciv != null) {
            desenharMarcadoresProciv(listaOcorrenciasProciv);
        }
        if (listaOcorrenciasTomTom != null) {
            desenharMarcadoresTomTom(listaOcorrenciasTomTom);
        }
        if (currentRoutePoints != null && !currentRoutePoints.isEmpty()) {
            currentRoutePolyline = googleMap.addPolyline(new PolylineOptions()
                    .addAll(currentRoutePoints)
                    .width(8f)
                    .color(Color.BLUE));
        }
    }

    private void desenharMarcadoresProciv(List<Ocorrencia> lista) {
        if (googleMap == null) return;
        for (Ocorrencia oc : lista) {
            if (oc == null || oc.getLatitude() == null || oc.getLongitude() == null) continue;
            LatLng pos = new LatLng(oc.getLatitude(), oc.getLongitude());
            String titulo = oc.getNatureza() != null ? oc.getNatureza() : "Ocorrencia";
            String distrito = oc.getDistrito() != null ? oc.getDistrito() : "";
            String concelho = oc.getConcelho() != null ? oc.getConcelho() : "";
            String snippet = (distrito + " - " + concelho).trim();

            MarkerOptions options = new MarkerOptions()
                    .position(pos)
                    .title(titulo)
                    .snippet(snippet);
            Marker marker = googleMap.addMarker(options);
            if (marker != null) {
                marker.setTag(oc);
            }
        }
    }

    private void desenharMarcadoresTomTom(List<Ocorrencia> lista) {
        if (googleMap == null) return;
        for (Ocorrencia oc : lista) {
            if (oc == null || oc.getLatitude() == null || oc.getLongitude() == null) continue;
            LatLng pos = new LatLng(oc.getLatitude(), oc.getLongitude());
            String titulo = oc.getNatureza() != null ? oc.getNatureza() : "Incidente";
            String snippet = oc.getDescricao() != null ? oc.getDescricao() : "TomTom";
            MarkerOptions options = new MarkerOptions()
                    .position(pos)
                    .title(titulo)
                    .snippet(snippet)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE));
            Marker marker = googleMap.addMarker(options);
            if (marker != null) {
                marker.setTag(oc);
            }
        }
    }

    private void mostrarDialogOcorrencia(Ocorrencia oc) {
        if (oc == null) {
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(this);
        View view = inflater.inflate(R.layout.dialog_ocorrencia, null, false);

        TextView txtNatureza = view.findViewById(R.id.txtNatureza);
        TextView txtLocalizacao = view.findViewById(R.id.txtLocalizacao);
        TextView txtDataHora = view.findViewById(R.id.txtDataHora);
        TextView txtEstado = view.findViewById(R.id.txtEstado);
        TextView txtDescricao = view.findViewById(R.id.txtDescricao);

        if (txtNatureza != null) {
            txtNatureza.setText(oc.getNatureza() != null ? oc.getNatureza() : "Sem natureza");
        }
        if (txtLocalizacao != null) {
            StringBuilder loc = new StringBuilder();
            if (oc.getDistrito() != null && !oc.getDistrito().isEmpty()) {
                loc.append(oc.getDistrito());
            }
            if (oc.getConcelho() != null && !oc.getConcelho().isEmpty()) {
                if (loc.length() > 0) loc.append(" / ");
                loc.append(oc.getConcelho());
            }
            if (oc.getFreguesia() != null && !oc.getFreguesia().isEmpty()) {
                if (loc.length() > 0) loc.append(" / ");
                loc.append(oc.getFreguesia());
            }
            txtLocalizacao.setText(loc.length() > 0 ? loc.toString() : "Sem localizacao");
        }
        if (txtDataHora != null) {
            String dataHora = oc.getDataOcorrencia();
            if (dataHora == null || dataHora.isEmpty()) {
                dataHora = oc.getData();
            }
            if (oc.getHoraOcorrencia() != null && !oc.getHoraOcorrencia().isEmpty()) {
                dataHora = (dataHora != null ? dataHora + " " : "") + oc.getHoraOcorrencia();
            }
            txtDataHora.setText(dataHora != null && !dataHora.isEmpty() ? dataHora : "Sem data/hora");
        }
        if (txtEstado != null) {
            String estado = oc.getEstadoOcorrencia() != null ? oc.getEstadoOcorrencia() : oc.getEstado();
            txtEstado.setText(estado != null ? estado : "Sem estado");
        }
        if (txtDescricao != null) {
            StringBuilder desc = new StringBuilder();
            if (oc.getDescricao() != null && !oc.getDescricao().isEmpty()) {
                desc.append(oc.getDescricao()).append("\n");
            }
            if (oc.getMeiosTerrestres() != null || oc.getMeiosAereos() != null) {
                desc.append("Meios: ")
                        .append(oc.getMeiosTerrestres() != null ? oc.getMeiosTerrestres() : "-")
                        .append(" / ")
                        .append(oc.getMeiosAereos() != null ? oc.getMeiosAereos() : "-")
                        .append("\n");
            }
            if (oc.getOperacionaisTerrestres() != null || oc.getOperacionaisAereos() != null) {
                desc.append("Operacionais: ")
                        .append(oc.getOperacionaisTerrestres() != null ? oc.getOperacionaisTerrestres() : "-")
                        .append(" / ")
                        .append(oc.getOperacionaisAereos() != null ? oc.getOperacionaisAereos() : "-")
                        .append("\n");
            }
            if (desc.length() == 0 && oc.getCamposExtras() != null && !oc.getCamposExtras().isEmpty()) {
                desc.append(oc.getCamposExtras().toString());
            }
            if (desc.length() == 0) {
                desc.append("Sem descricao adicional");
            }
            txtDescricao.setText(desc.toString());
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .setNeutralButton("Rota segura", (d, which) -> solicitarRotaSegura(oc))
                .setPositiveButton("Fechar", (d, which) -> d.dismiss())
                .create();
        dialog.show();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void solicitarRotaSegura(Ocorrencia destino) {
        if (currentUserLocation == null) {
            Toast.makeText(this, "Ainda nao tenho a tua localizacao", Toast.LENGTH_LONG).show();
            return;
        }
        if (destino == null || destino.getLatitude() == null || destino.getLongitude() == null) {
            Toast.makeText(this, "Destino invalido", Toast.LENGTH_LONG).show();
            return;
        }
        LatLng start = new LatLng(currentUserLocation.getLatitude(), currentUserLocation.getLongitude());
        LatLng end = new LatLng(destino.getLatitude(), destino.getLongitude());

        List<Ocorrencia> todas = getTodasOcorrencias();
        tomTomService.getSafeRoute(start, end, todas, new TomTomService.RouteCallback() {
            @Override
            public void onSuccess(List<LatLng> points) {
                runOnUiThread(() -> desenharRota(points));
            }

            @Override
            public void onError(Throwable t) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this, "Nao foi possivel calcular rota segura", Toast.LENGTH_LONG).show());
            }
        });
    }

    private List<Ocorrencia> getTodasOcorrencias() {
        List<Ocorrencia> todas = new ArrayList<>();
        if (listaOcorrenciasProciv != null) todas.addAll(listaOcorrenciasProciv);
        if (listaOcorrenciasTomTom != null) todas.addAll(listaOcorrenciasTomTom);
        return todas;
    }

    private void desenharRota(List<LatLng> points) {
        if (googleMap == null || points == null || points.isEmpty()) return;
        if (currentRoutePolyline != null) {
            currentRoutePolyline.remove();
        }
        currentRoutePoints = points;
        currentRoutePolyline = googleMap.addPolyline(new PolylineOptions()
                .addAll(points)
                .width(8f)
                .color(Color.BLUE));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancellationTokenSource.cancel();
    }
}
