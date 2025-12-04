package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.IntentSenderRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
// import androidx.appcompat.app.AppCompatActivity; // Удалено
import androidx.core.app.ActivityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.common.api.ResolvableApiException;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.LocationSettingsRequest;
import com.google.android.gms.location.LocationSettingsResponse;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.SettingsClient;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Transaction;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SelectLocationActivity extends BaseActivity implements FishingLocationAdapter.OnCityClickListener {

    private static final String API_KEY = "6221911f4a64498591173144251310";
    private static final String PROGNOZ_COLLECTION = "prognoz_klev";
    private static final String CITIES_FIELD = "Locations";
    private static final String COUNTERS_COLLECTION = "Auto_increment_schetchik_add_inf";
    private static final String PROGNOZ_KLEV_COUNTER_DOC = "prognoz_klev_counter";

    private RecyclerView rvUserCities;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private final List<String> cityList = new ArrayList<>();
    private FishingLocationAdapter cityAdapter;
    private WeatherService weatherService;

    // Для GPS
    private FusedLocationProviderClient fusedLocationClient;
    private EditText tempInputForGps;

    private final ActivityResultLauncher<String[]> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            result -> {
                Boolean fineLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false);
                Boolean coarseLocationGranted = result.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false);
                if (fineLocationGranted != null && fineLocationGranted || coarseLocationGranted != null && coarseLocationGranted) {
                    checkLocationSettingsAndDetect();
                } else {
                    Toast.makeText(this, "Для поиска города нужно разрешение на геолокацию", Toast.LENGTH_SHORT).show();
                }
            }
    );

    private final ActivityResultLauncher<IntentSenderRequest> gpsResolutionLauncher = registerForActivityResult(
            new ActivityResultContracts.StartIntentSenderForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    detectCityByGps();
                } else {
                    Toast.makeText(this, "GPS необходим для определения местоположения", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_select_location);

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        // --- ИСПРАВЛЕНИЕ 2: Поднимаем кнопку выше ---
        View root = findViewById(R.id.locations_root);
        View btnAddCity = findViewById(R.id.btnAddCity); // Находим кнопку

        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

                // Отступ для Toolbar
                findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);

                // Отступ для списка, чтобы он не перекрывался кнопкой
                rvUserCities.setPadding(0, 0, 0, bottomInset + 200);

                // ПОДНИМАЕМ КНОПКУ: берем её отступы и добавляем нижний системный отступ + 32dp
                ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) btnAddCity.getLayoutParams();
                params.bottomMargin = bottomInset + 32;
                btnAddCity.setLayoutParams(params);

                return insets;
            });
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        initApi();

        rvUserCities = findViewById(R.id.rvUserCities);
        // Обработчик кнопки добавления города (той, что внизу)
        btnAddCity.setOnClickListener(v -> showAddCityDialog());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        rvUserCities.setLayoutManager(new LinearLayoutManager(this));
        cityAdapter = new FishingLocationAdapter(cityList, weatherService, API_KEY, this);
        rvUserCities.setAdapter(cityAdapter);

        loadCitiesFromFirebase();
        setupSwipeToDelete();
    }

    private void initApi() {
        Retrofit retrofit = new Retrofit.Builder().baseUrl(WeatherService.BASE_URL).addConverterFactory(GsonConverterFactory.create()).build();
        weatherService = retrofit.create(WeatherService.class);
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT | ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) { return false; }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                String cityToRemove = cityAdapter.getCityAt(position);
                removeCityFromFirebase(cityToRemove);
            }
        };
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(rvUserCities);
    }

    private void loadCitiesFromFirebase() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        db.collection(PROGNOZ_COLLECTION).document(user.getUid()).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                List<String> cities = (List<String>) documentSnapshot.get(CITIES_FIELD);
                if (cities != null) {
                    cityList.clear();
                    cityList.addAll(cities);
                    cityAdapter.updateCities(cityList);
                }
            }
        });
    }

    private void showAddCityDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_add_city_fishing, null);
        builder.setView(dialogView);

        final EditText input = dialogView.findViewById(R.id.et_input_city);
        tempInputForGps = input;

        final AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        TextView btnGps = dialogView.findViewById(R.id.btn_find_gps);
        btnGps.setOnClickListener(v -> {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                checkLocationSettingsAndDetect();
            } else {
                requestPermissionLauncher.launch(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                });
            }
        });

        dialogView.findViewById(R.id.btn_dialog_cancel).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_dialog_add).setOnClickListener(v -> {
            String cityName = input.getText().toString().trim();
            if (!cityName.isEmpty()) {
                validateAndAddCity(cityName);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    private void checkLocationSettingsAndDetect() {
        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10000).build();
        LocationSettingsRequest.Builder builder = new LocationSettingsRequest.Builder()
                .addLocationRequest(locationRequest);

        SettingsClient client = LocationServices.getSettingsClient(this);
        Task<LocationSettingsResponse> task = client.checkLocationSettings(builder.build());

        task.addOnSuccessListener(this, locationSettingsResponse -> {
            detectCityByGps();
        });

        task.addOnFailureListener(this, e -> {
            if (e instanceof ResolvableApiException) {
                try {
                    ResolvableApiException resolvable = (ResolvableApiException) e;
                    IntentSenderRequest intentSenderRequest = new IntentSenderRequest.Builder(resolvable.getResolution()).build();
                    gpsResolutionLauncher.launch(intentSenderRequest);
                } catch (Exception sendEx) {
                    // Ignore
                }
            } else {
                Toast.makeText(this, "Устройство не поддерживает определение местоположения", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void detectCityByGps() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        Toast.makeText(this, "Определение местоположения...", Toast.LENGTH_SHORT).show();

        // 1. Сначала пробуем получить последнее известное местоположение
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                decodeLocation(location);
            } else {
                // --- ИСПРАВЛЕНИЕ 1: Если LastLocation == null, запрашиваем свежее ---
                CancellationTokenSource cancellationTokenSource = new CancellationTokenSource();
                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.getToken())
                        .addOnSuccessListener(this, freshLocation -> {
                            if (freshLocation != null) {
                                decodeLocation(freshLocation);
                            } else {
                                Toast.makeText(SelectLocationActivity.this, "Не удалось получить координаты. Попробуйте еще раз.", Toast.LENGTH_SHORT).show();
                            }
                        })
                        .addOnFailureListener(e -> {
                            Toast.makeText(SelectLocationActivity.this, "Ошибка GPS: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        });
            }
        });
    }

    // Вспомогательный метод для геокодирования
    private void decodeLocation(Location location) {
        try {
            Geocoder geocoder = new Geocoder(SelectLocationActivity.this, new Locale("ru"));
            List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);

            if (addresses != null && !addresses.isEmpty()) {
                String city = addresses.get(0).getLocality();
                if (city == null) {
                    city = addresses.get(0).getSubAdminArea();
                }

                if (city != null && !city.isEmpty()) {
                    if (tempInputForGps != null) {
                        tempInputForGps.setText(city);
                        tempInputForGps.setSelection(city.length());
                    }
                    Toast.makeText(SelectLocationActivity.this, "Найден город: " + city, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(SelectLocationActivity.this, "Не удалось определить название города", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(SelectLocationActivity.this, "Адрес не найден", Toast.LENGTH_SHORT).show();
            }
        } catch (IOException e) {
            Log.e("GPS", "Ошибка геокодера", e);
            Toast.makeText(SelectLocationActivity.this, "Ошибка сети или геокодера", Toast.LENGTH_SHORT).show();
        }
    }

    private void validateAndAddCity(String cityName) {
        weatherService.getForecast(API_KEY, cityName, 1, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    addCityToFirebase(cityName);
                } else {
                    Toast.makeText(SelectLocationActivity.this, "Город '" + cityName + "' не найден в базе погоды", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {
                Toast.makeText(SelectLocationActivity.this, "Ошибка сети", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addCityToFirebase(final String cityName) {
        final FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        if (cityList.contains(cityName)) {
            Toast.makeText(this, "Этот город уже в списке", Toast.LENGTH_SHORT).show();
            return;
        }

        final DocumentReference prognozDocRef = db.collection(PROGNOZ_COLLECTION).document(user.getUid());
        final DocumentReference counterDocRef = db.collection(COUNTERS_COLLECTION).document(PROGNOZ_KLEV_COUNTER_DOC);

        db.runTransaction((Transaction.Function<Void>) transaction -> {
            DocumentSnapshot prognozSnap = transaction.get(prognozDocRef);
            DocumentSnapshot counterSnap = transaction.get(counterDocRef);

            List<String> currentCities = new ArrayList<>();
            if (prognozSnap.exists() && prognozSnap.contains(CITIES_FIELD)) {
                currentCities.addAll((List<String>) prognozSnap.get(CITIES_FIELD));
            }
            currentCities.add(cityName);

            Map<String, Object> dataToUpdate = new HashMap<>();
            dataToUpdate.put(CITIES_FIELD, currentCities);

            if (!prognozSnap.contains("ID_prognoz_klev")) {
                Long lastId = counterSnap.getLong("last_id");
                if (lastId == null) {
                    throw new FirebaseFirestoreException("Документ-счетчик 'prognoz_klev_counter' не найден!", FirebaseFirestoreException.Code.ABORTED);
                }
                long newPrognozId = lastId + 1;
                dataToUpdate.put("ID_prognoz_klev", newPrognozId);
                transaction.update(counterDocRef, "last_id", newPrognozId);
            }

            transaction.set(prognozDocRef, dataToUpdate, SetOptions.merge());
            return null;
        }).addOnSuccessListener(aVoid -> {
            Toast.makeText(SelectLocationActivity.this, cityName + " добавлен.", Toast.LENGTH_SHORT).show();
            loadCitiesFromFirebase();
        }).addOnFailureListener(e -> {
            Log.w("Firestore", "Транзакция добавления города провалена.", e);
            Toast.makeText(SelectLocationActivity.this, "Ошибка добавления города.", Toast.LENGTH_LONG).show();
        });
    }

    private void removeCityFromFirebase(String cityName) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;
        cityList.remove(cityName);
        DocumentReference docRef = db.collection(PROGNOZ_COLLECTION).document(user.getUid());
        docRef.update(CITIES_FIELD, cityList)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(SelectLocationActivity.this, cityName + " удален", Toast.LENGTH_SHORT).show();
                    cityAdapter.updateCities(cityList);
                })
                .addOnFailureListener(e -> Toast.makeText(SelectLocationActivity.this, "Ошибка удаления", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onCitySelected(String selectedCity) {
        Intent resultIntent = new Intent();
        resultIntent.putExtra("selected_city", selectedCity);
        setResult(RESULT_OK, resultIntent);
        finish();
    }
}