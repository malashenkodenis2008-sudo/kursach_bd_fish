package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends AppCompatActivity {

    private static final String API_KEY = "4ea12750e83341aeb38184051252810";
    private static final String DEFAULT_CITY = "Минск";
    private static final String COLLECTION_NAME = "aditional_information_for_user";

    public static FullScreenVideoView videoBackground;

    private int currentVideoId = 0;
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private TextView tvCityName, tvCurrentTemp, tvDescription, tvMinMaxTemp;
    private SunMoonArcView sunMoonArcView;
    private TextView tvSunriseTime, tvSunsetTime, tvMoonriseTime, tvMoonsetTime;
    private View humidityCell, feelsLikeCell, windSpeedCell, windDirCell,
            uvIndexCell, pressureCell, cloudinessCell, visibilityCell, altitudeCell;
    private FusedLocationProviderClient fusedLocationClient;
    private WeatherService weatherService;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
//        FirestoreUploader.uploadLineGuideArticle();
//        FirestoreUploader.uploadReelGuideArticle();
//        FirestoreUploader.uploadRodGuideArticle();
//        FirestoreUploader.uploadAllFishDetails()
//        FirestoreUploader.uploadAllFishData();
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_main);

        userDataManager = UserDataManager.getInstance();
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        if (videoBackground == null) {
            videoBackground = new FullScreenVideoView(this);
            videoBackground.setOnPreparedListener(mp -> {
                mp.setVolume(0f, 0f);
                mp.setLooping(true);
            });
            ((ViewGroup) getWindow().getDecorView()).addView(videoBackground, 0);
        }

        View mainContentRoot = findViewById(R.id.drawer_layout);
        if (mainContentRoot != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainContentRoot, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

                View contentContainer = findViewById(R.id.content_container);
                contentContainer.setPadding(0, topInset, 0, bottomInset);

                return insets;
            });
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);
        ImageButton btnMenu = findViewById(R.id.btnMenu);
        ImageButton btnLocations = findViewById(R.id.btnLocations);

        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        btnLocations.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, LocationsActivity.class);
            locationsLauncher.launch(intent);
        });


        DisplayMetrics metrics = new DisplayMetrics();
        getWindowManager().getDefaultDisplay().getMetrics(metrics);

        final int edgeSize = metrics.widthPixels / 3;
        try {

            java.lang.reflect.Field field = DrawerLayout.class.getDeclaredField("mEdgeSize");
            field.setAccessible(true);
            field.setInt(drawerLayout, edgeSize);
        } catch (Exception e) {
            Log.e("MainActivity", "Не удалось изменить область свайпа", e);
        }

        // НАЧАЛО ИСПРАВЛЕННОГО БЛОКА

            NavigationView navigationView = findViewById(R.id.nav_view); // Убедитесь, что ID правильный
            DrawerLayout drawerLayout = findViewById(R.id.drawer_layout); // Убедитесь, что ID правильный
            navigationView.setCheckedItem(R.id.nav_weather);

            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();
                Menu menu = navigationView.getMenu();

                // 1. Обработка нажатия на "Справочник"
                if (id == R.id.nav_literature) {
                    boolean isSubmenuVisible = menu.findItem(R.id.nav_sub_fish).isVisible();
                    menu.setGroupVisible(R.id.group_submenu, !isSubmenuVisible);
                    return true;
                }

                // 2. Закрываем боковое меню
                drawerLayout.closeDrawer(GravityCompat.START);

                // 3. Если мы уже на этом экране, ничего не делаем.
                if (id == R.id.nav_weather) {
                    return true;
                }

                // 4. Используем Handler для плавной анимации
                new Handler(Looper.getMainLooper()).postDelayed(() -> {

                    // ===================== ИСПРАВЛЕНИЕ ЗДЕСЬ =====================
                    // Теперь только "Лески" считаются разделом в разработке

                    // ===================== КОНЕЦ ИСПРАВЛЕНИЯ =====================

                    // 6. Основная логика навигации
                    Intent intent = null;
                    if (id == R.id.nav_profile) {
                        intent = new Intent(this, ProfileActivity.class);
                    } else if (id == R.id.nav_weather) {
                        intent = new Intent(this, MainActivity.class);
                    } else if (id == R.id.nav_fishing) {
                        intent = new Intent(this, FishingForecastActivity.class);
                    } else if (id == R.id.nav_camera) {
                        intent = new Intent(this, SmartCameraActivity.class);
                    } else if (id == R.id.nav_collection) {
                        intent = new Intent(this, CollectionActivity.class);
                    } else if (id == R.id.nav_maps) {
                        intent = new Intent(this, MapActivity.class);
                    }
                    else if (id == R.id.nav_sub_fish) {
                        intent = new Intent(this, FishGuideActivity.class);
                    } else if (id == R.id.nav_sub_rods) {
                        intent = new Intent(this, RodGuideActivity.class);
                    }
                    // Теперь этот блок будет выполняться
                    else if (id == R.id.nav_sub_reels) {
                        intent = new Intent(this, ReelGuideActivity.class);
                    }
                    else if (id == R.id.nav_sub_lines) {
                        intent = new Intent(this, LineGuideActivity.class);
                    }

                    // 7. Запускаем новый экран и ОБЯЗАТЕЛЬНО закрываем старый
                    if (intent != null) {
                        startActivity(intent);
                        finish();
                    }

                }, 250);

                return true;
            });


// КОНЕЦ ИСПРАВЛЕННОГО БЛОКА

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    finish();
                }
            }
        });

        updateNavHeader();
        initViews();
        initApi();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        checkLastSelectedCityAndFetchWeather();
    }

    public static void resetVideoBackground() {
        if (videoBackground != null) {
            if (videoBackground.getParent() != null) {
                ((ViewGroup) videoBackground.getParent()).removeView(videoBackground);
            }
        }
        videoBackground = null;
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
        if (videoBackground != null && !videoBackground.isPlaying()) {
            videoBackground.start();
        }
        if (navigationView != null) {
            navigationView.setCheckedItem(R.id.nav_weather);
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
    }

    private void updateWeatherBackground(int isDay) {
        int videoId = R.raw.background_day;

        if (currentVideoId != videoId) {
            currentVideoId = videoId;
            String videoPath = "android.resource://" + getPackageName() + "/" + videoId;
            Uri videoUri = Uri.parse(videoPath);
            videoBackground.setVideoURI(videoUri);
            videoBackground.start();
        }
    }

    private void checkLastSelectedCityAndFetchWeather() {
        if (mAuth.getCurrentUser() != null) {
            DocumentReference docRef = db.collection("user_cities").document(mAuth.getCurrentUser().getUid());
            docRef.get().addOnSuccessListener(documentSnapshot -> {
                if (documentSnapshot.exists() && documentSnapshot.contains("cities")) {
                    List<String> cities = (List<String>) documentSnapshot.get("cities");
                    if (cities != null && !cities.isEmpty()) {
                        String lastCityInList = cities.get(cities.size() - 1);
                        fetchWeather(lastCityInList);
                    } else {
                        fetchWeather(DEFAULT_CITY);
                    }
                } else {
                    fetchWeather(DEFAULT_CITY);
                }
            }).addOnFailureListener(e -> fetchWeather(DEFAULT_CITY));
        } else {
            checkLocationPermission();
        }
    }

    private void getLastLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            fetchWeather(DEFAULT_CITY);
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                String locationString = location.getLatitude() + "," + location.getLongitude();
                fetchWeather(locationString);
            } else {
                fetchWeather(DEFAULT_CITY);
            }
        });
    }

    private void updateNavHeader() {
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvUserEmail.setText(user.getEmail());

            db.collection(COLLECTION_NAME).document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists() && documentSnapshot.contains("profileImageUrl")) {
                            String imageUrl = documentSnapshot.getString("profileImageUrl");
                            if (imageUrl != null && !imageUrl.isEmpty()) {
                                Glide.with(this).load(imageUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                            } else {
                                ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                            }
                        } else {
                            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                        }
                    });

            ivProfilePic.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ProfileActivity.class);
                startActivity(intent);
                drawerLayout.closeDrawer(GravityCompat.START);
            });

            if (userDataManager.username != null && !userDataManager.username.isEmpty()) {
                if (!TextUtils.isEmpty(userDataManager.firstName)) {
                    tvUsername.setText(userDataManager.firstName);
                } else {
                    tvUsername.setText(userDataManager.username);
                }
            } else {
                DocumentReference df = db.collection("Users").document(user.getUid());
                df.get().addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        userDataManager.username = documentSnapshot.getString("username");
                    }
                    db.collection(COLLECTION_NAME).document(user.getUid()).get().addOnSuccessListener(additionalInfoDoc -> {
                        if (additionalInfoDoc.exists()) {
                            userDataManager.firstName = additionalInfoDoc.getString("firstName");
                        }
                        if (!TextUtils.isEmpty(userDataManager.firstName)) {
                            tvUsername.setText(userDataManager.firstName);
                        } else {
                            tvUsername.setText(userDataManager.username);
                        }
                    });
                });
            }
        }
    }

    private void updateUI(WeatherApiResponse data) {
        updateWeatherBackground(data.current.isDay);

        tvCityName.setText(data.location.name);
        tvCurrentTemp.setText(String.format(Locale.getDefault(), "%.0f°", data.current.tempC));
        tvDescription.setText(data.current.condition.text);
        WeatherApiResponse.ForecastDay todayForecast = data.forecast.forecastday.get(0);
        String minMax = String.format(Locale.getDefault(), "Макс.: %.0f° / Мин.: %.0f°", todayForecast.day.maxtempC, todayForecast.day.mintempC);
        tvMinMaxTemp.setText(minMax);

        List<WeatherApiResponse.Hour> futureHours = new ArrayList<>();
        long currentTime = data.location.localtimeEpoch;
        for (WeatherApiResponse.ForecastDay day : data.forecast.forecastday) {
            for (WeatherApiResponse.Hour hour : day.hour) {
                if (hour.timeEpoch >= currentTime) {
                    futureHours.add(hour);
                }
            }
        }

        RecyclerView rvHourlyForecast = findViewById(R.id.rvHourlyForecast);
        rvHourlyForecast.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        HourlyForecastAdapter hourlyAdapter = new HourlyForecastAdapter(futureHours);
        rvHourlyForecast.setAdapter(hourlyAdapter);

        RecyclerView rvDailyForecast = findViewById(R.id.rvDailyForecast);
        rvDailyForecast.setLayoutManager(new LinearLayoutManager(this));
        DailyForecastAdapter dailyAdapter = new DailyForecastAdapter(data.forecast.forecastday);
        rvDailyForecast.setAdapter(dailyAdapter);

        WeatherApiResponse.Astro astro = todayForecast.astro;
        sunMoonArcView.updateData(astro.sunrise, astro.sunset);
        tvSunriseTime.setText(SunMoonArcView.formatTo24h(astro.sunrise));
        tvSunsetTime.setText(SunMoonArcView.formatTo24h(astro.sunset));
        tvMoonriseTime.setText(SunMoonArcView.formatTo24h(astro.moonrise));
        tvMoonsetTime.setText(SunMoonArcView.formatTo24h(astro.moonset));

        WeatherApiResponse.Current current = data.current;
        setInfoCell(humidityCell, R.drawable.ic_info_humidity, "Влажность", current.humidity + " %");
        setInfoCell(feelsLikeCell, R.drawable.ic_info_feels_like, "Ощущение", String.format(Locale.getDefault(), "%.0f°", current.feelslikeC));
        setInfoCell(windSpeedCell, R.drawable.ic_info_wind_speed, "Скорость ветра", "баллы: " + convertKphToBeaufort(current.windKph));
        setInfoCell(windDirCell, R.drawable.ic_info_wind_dir, "Направление", convertWindDirection(current.windDir));
        setInfoCell(uvIndexCell, R.drawable.ic_info_uv, "Индекс УФ", getUvIndexDescription(current.uv));
        setInfoCell(pressureCell, R.drawable.ic_info_pressure, "Давление", String.format(Locale.getDefault(), "%.0f гПа", current.pressureMb));
        setInfoCell(cloudinessCell, R.drawable.ic_info_cloudiness, "Облачность", current.cloud + " %");
        setInfoCell(visibilityCell, R.drawable.ic_info_visibility, "Видимость", String.format(Locale.getDefault(), "%.0f км", current.visKm));
        setInfoCell(altitudeCell, R.drawable.ic_info_altitude, "Высота", "Отсутствует");
    }

    private void initViews() {
        tvCityName = findViewById(R.id.tvCityName);
        tvCurrentTemp = findViewById(R.id.tvCurrentTemp);
        tvDescription = findViewById(R.id.tvDescription);
        tvMinMaxTemp = findViewById(R.id.tvMinMaxTemp);

        sunMoonArcView = findViewById(R.id.sunMoonArcView);
        tvSunriseTime = findViewById(R.id.tvSunriseTime);
        tvSunsetTime = findViewById(R.id.tvSunsetTime);
        tvMoonriseTime = findViewById(R.id.tvMoonriseTime);
        tvMoonsetTime = findViewById(R.id.tvMoonsetTime);
        humidityCell = findViewById(R.id.humidity_cell);
        feelsLikeCell = findViewById(R.id.feels_like_cell);
        windSpeedCell = findViewById(R.id.wind_speed_cell);
        windDirCell = findViewById(R.id.wind_dir_cell);
        uvIndexCell = findViewById(R.id.uv_index_cell);
        pressureCell = findViewById(R.id.pressure_cell);
        cloudinessCell = findViewById(R.id.cloudiness_cell);
        visibilityCell = findViewById(R.id.visibility_cell);
        altitudeCell = findViewById(R.id.altitude_cell);
    }

    private void setInfoCell(View cell, int iconResId, String title, String value) {
        if (cell == null) return;
        ImageView ivIcon = cell.findViewById(R.id.ivInfoIcon);
        TextView tvTitle = cell.findViewById(R.id.tvInfoTitle);
        TextView tvValue = cell.findViewById(R.id.tvInfoValue);
        if (ivIcon != null && tvTitle != null && tvValue != null) {
            ivIcon.setImageResource(iconResId);
            tvTitle.setText(title);
            tvValue.setText(value);
        }
    }

    private String convertWindDirection(String windDir) {
        if (windDir == null || windDir.isEmpty()) {
            return "-";
        }

        StringBuilder result = new StringBuilder();
        for (int i = 0; i < windDir.length(); i++) {
            char directionChar = windDir.charAt(i);
            switch (directionChar) {
                case 'N':
                    result.append("С");
                    break;
                case 'S':
                    result.append("Ю");
                    break;
                case 'E':
                    result.append("В");
                    break;
                case 'W':
                    result.append("З");
                    break;
                default:
                    result.append(directionChar);
                    break;
            }
            if (i < windDir.length() - 1) {
                result.append("-");
            }
        }
        return result.toString();
    }

    private String getUvIndexDescription(float uv) {
        if (uv <= 2) return "Низкий"; if (uv <= 5) return "Средний"; if (uv <= 7) return "Высокий"; if (uv <= 10) return "Очень высокий"; return "Экстремальный";
    }
    private int convertKphToBeaufort(float kph) {
        if (kph < 1) return 0; if (kph <= 5) return 1; if (kph <= 11) return 2; if (kph <= 19) return 3; if (kph <= 28) return 4; if (kph <= 38) return 5; if (kph <= 49) return 6; if (kph <= 61) return 7; if (kph <= 74) return 8; if (kph <= 88) return 9; if (kph <= 102) return 10; if (kph <= 117) return 11; return 12;
    }

    private final ActivityResultLauncher<Intent> locationsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String selectedCity = result.getData().getStringExtra("selected_city");
                    if (selectedCity != null) { fetchWeather(selectedCity); }
                }
            });

    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(),
            isGranted -> {
                if (isGranted) {
                    getLastLocation();
                } else {
                    Toast.makeText(this, "Разрешение на геолокацию необходимо", Toast.LENGTH_LONG).show();
                    fetchWeather(DEFAULT_CITY);
                }
            });

    private void initApi() {
        Retrofit retrofit = new Retrofit.Builder().baseUrl(WeatherService.BASE_URL).addConverterFactory(GsonConverterFactory.create()).build();
        weatherService = retrofit.create(WeatherService.class);
    }

    private void checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getLastLocation();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void fetchWeather(String location) {
        if (location == null || location.isEmpty()) {
            Toast.makeText(this, "Не указан город.", Toast.LENGTH_SHORT).show();
            return;
        }
        weatherService.getForecast(API_KEY, location, 7, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    updateUI(response.body());
                } else {
                    try {
                        Toast.makeText(MainActivity.this, "Ошибка: " + response.code() + " " + Objects.requireNonNull(response.errorBody()).string(), Toast.LENGTH_LONG).show();
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Ошибка: " + response.code(), Toast.LENGTH_LONG).show();
                    }
                }
            }
            @Override
            public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {
                Toast.makeText(MainActivity.this, "Сетевая ошибка: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}