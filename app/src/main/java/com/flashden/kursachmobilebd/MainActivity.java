package com.flashden.kursachmobilebd;

import android.Manifest;
import android.app.Activity;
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
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class MainActivity extends BaseActivity {

    private static final String API_KEY = "0917d17824a14b14938155310252611";
    private static final String DEFAULT_CITY = "Минск";
    public static FullScreenVideoView videoBackground;
    private static int currentVideoId = 0;

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private TextView tvCityName, tvCurrentTemp, tvDescription, tvMinMaxTemp;
    private SunMoonArcView sunMoonArcView;
    private TextView tvSunriseTime, tvSunsetTime, tvMoonriseTime, tvMoonsetTime;
    private View humidityCell, feelsLikeCell, windSpeedCell, windDirCell, uvIndexCell, pressureCell, cloudinessCell, visibilityCell, altitudeCell;
    private FusedLocationProviderClient fusedLocationClient;
    private WeatherService weatherService;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().getDecorView().setBackgroundColor(Color.BLACK);

        setContentView(R.layout.activity_main);

        userDataManager = UserDataManager.getInstance();
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        View mainContentRoot = findViewById(R.id.main_content_root);
        if (mainContentRoot != null) {
            ViewCompat.setOnApplyWindowInsetsListener(mainContentRoot, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                v.setPadding(0, topInset, 0, bottomInset);
                return insets;
            });
        }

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

        setupNavigationDrawer();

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

        initViews();
        initApi();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        attachVideoTo(this);

        WeatherApiResponse preloadedWeather = (WeatherApiResponse) getIntent().getSerializableExtra("PRELOADED_WEATHER");
        if (preloadedWeather != null) {
            updateUI(preloadedWeather);
        } else {
            checkLastSelectedCityAndFetchWeather();
        }

        updateNavHeader();
    }

    public static void attachVideoTo(Activity activity) {
        if (videoBackground == null) {
            videoBackground = new FullScreenVideoView(activity.getApplicationContext());
            videoBackground.setOnPreparedListener(mp -> { mp.setVolume(0f, 0f); mp.setLooping(true); });
            if (currentVideoId == 0) currentVideoId = R.raw.background_day;
            videoBackground.setVideoURI(Uri.parse("android.resource://" + activity.getPackageName() + "/" + currentVideoId));
        }
        if (videoBackground.getParent() != null) ((ViewGroup) videoBackground.getParent()).removeView(videoBackground);
        ViewGroup rootView = activity.findViewById(android.R.id.content);
        if (rootView.getChildCount() > 0 && rootView.getChildAt(0) instanceof ViewGroup) {
            ((ViewGroup) rootView.getChildAt(0)).addView(videoBackground, 0, new ViewGroup.LayoutParams(-1, -1));
        }
        if (!videoBackground.isPlaying()) videoBackground.start();
    }

    public static void resetVideoBackground() {
        if (videoBackground != null) {
            if (videoBackground.getParent() != null) ((ViewGroup) videoBackground.getParent()).removeView(videoBackground);
            videoBackground = null;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
        navigationView.setCheckedItem(R.id.nav_weather);
        attachVideoTo(this);
    }

    private void updateWeatherBackground(int isDay) {
        int videoId = (isDay == 1) ? R.raw.background_day : R.raw.background_day;
        if (currentVideoId != videoId) {
            currentVideoId = videoId;
            videoBackground.setVideoURI(Uri.parse("android.resource://" + getPackageName() + "/" + videoId));
            videoBackground.start();
        }
    }

    private void setupNavigationDrawer() {
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_literature) {
                boolean isVisible = navigationView.getMenu().findItem(R.id.nav_sub_fish).isVisible();
                navigationView.getMenu().setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_weather) return true;
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent intent = null;
                if (id == R.id.nav_profile) intent = new Intent(this, ProfileActivity.class);
                else if (id == R.id.nav_fishing) intent = new Intent(this, FishingForecastActivity.class);
                else if (id == R.id.nav_camera) intent = new Intent(this, SmartCameraActivity.class);
                else if (id == R.id.nav_collection) intent = new Intent(this, CollectionActivity.class);
                else if (id == R.id.nav_maps) intent = new Intent(this, MapActivity.class);
                else if (id == R.id.nav_sub_fish) intent = new Intent(this, FishGuideActivity.class);
                else if (id == R.id.nav_sub_rods) intent = new Intent(this, RodGuideActivity.class);
                else if (id == R.id.nav_sub_reels) intent = new Intent(this, ReelGuideActivity.class);
                else if (id == R.id.nav_sub_lines) intent = new Intent(this, LineGuideActivity.class);
                if (intent != null) {
                    intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(intent);
                }
            }, 250);
            return true;
        });

        findViewById(R.id.btnMenu).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.btnLocations).setOnClickListener(v -> locationsLauncher.launch(new Intent(this, LocationsActivity.class)));
    }

    private void updateNavHeader() {
        View header = navigationView.getHeaderView(0);
        TextView tvUserEmail = header.findViewById(R.id.tvUserEmail);
        TextView tvUsername = header.findViewById(R.id.tvUsername);
        ImageView ivProfile = header.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String email = user.getEmail();
            tvUserEmail.setText(email);

            // КЭШ
            String cachedName = userDataManager.getFirstName();
            if (!TextUtils.isEmpty(cachedName) && !"Nil".equals(cachedName)) tvUsername.setText(cachedName);
            else if (!TextUtils.isEmpty(userDataManager.getUsername())) tvUsername.setText(userDataManager.getUsername());
            else tvUsername.setText("Загрузка...");

            String cachedPhoto = userDataManager.getProfileImageUrl();
            if (!TextUtils.isEmpty(cachedPhoto)) Glide.with(this).load(cachedPhoto).placeholder(R.drawable.ic_menu_profile).into(ivProfile);

            // ЗАГРУЗКА ИЗ СЕТИ
            db.collection("aditional_information_for_user").document(user.getUid()).get()
                    .addOnSuccessListener(snap -> {
                        if (snap.exists()) {
                            String photo = snap.getString("profileImageUrl");
                            if (!TextUtils.isEmpty(photo)) {
                                userDataManager.setProfileImageUrl(photo);
                                Glide.with(this).load(photo).placeholder(R.drawable.ic_menu_profile).into(ivProfile);
                            }
                            String fName = snap.getString("firstName");
                            // ФИЛЬТР NIL
                            if (!TextUtils.isEmpty(fName) && !fName.equals("Nil")) {
                                userDataManager.setFirstName(fName);
                                tvUsername.setText(fName);
                            }
                        }
                    });

            db.collection("Users").document(user.getUid()).get().addOnSuccessListener(snap -> {
                if (snap.exists()) {
                    String username = snap.getString("username");
                    userDataManager.setUsername(username);
                    if (tvUsername.getText().toString().equals("Загрузка...") || tvUsername.getText().toString().equals("Nil")) {
                        tvUsername.setText(username);
                    }
                }
            });

            ivProfile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        } else {
            tvUsername.setText("Гость");
            tvUserEmail.setText("Войдите в аккаунт");
            ivProfile.setImageResource(R.drawable.ic_menu_profile);
        }
    }

    private void checkLastSelectedCityAndFetchWeather() {
        if (mAuth.getCurrentUser() != null) {
            db.collection("user_cities").document(mAuth.getCurrentUser().getUid()).get().addOnSuccessListener(snap -> {
                if (snap.exists() && snap.contains("cities")) {
                    List<String> cities = (List<String>) snap.get("cities");
                    fetchWeather((cities != null && !cities.isEmpty()) ? cities.get(cities.size() - 1) : DEFAULT_CITY);
                } else fetchWeather(DEFAULT_CITY);
            }).addOnFailureListener(e -> fetchWeather(DEFAULT_CITY));
        } else checkLocationPermission();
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

    private void initApi() {
        weatherService = new Retrofit.Builder().baseUrl(WeatherService.BASE_URL).addConverterFactory(GsonConverterFactory.create()).build().create(WeatherService.class);
    }

    private final ActivityResultLauncher<Intent> locationsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String city = result.getData().getStringExtra("selected_city");
                    if (city != null) fetchWeather(city);
                }
            });

    private final ActivityResultLauncher<String> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) getLastLocation(); else fetchWeather(DEFAULT_CITY);
            });

    private void checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) getLastLocation();
        else requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private void getLastLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) { fetchWeather(DEFAULT_CITY); return; }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> fetchWeather(location != null ? location.getLatitude() + "," + location.getLongitude() : DEFAULT_CITY));
    }

    private void fetchWeather(String location) {
        weatherService.getForecast(API_KEY, location, 7, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) updateUI(response.body());
            }
            @Override public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {}
        });
    }

    private void updateUI(WeatherApiResponse data) {
        updateWeatherBackground(data.current.isDay);
        tvCityName.setText(data.location.name);
        tvCurrentTemp.setText(String.format(Locale.getDefault(), "%d°", Math.round(data.current.tempC)));

        String conditionText = data.current.condition.text;
        if (conditionText != null && conditionText.equalsIgnoreCase("Дымка")) {
            conditionText = "Пасмурно";
        }
        tvDescription.setText(conditionText);

        WeatherApiResponse.ForecastDay today = data.forecast.forecastday.get(0);
        tvMinMaxTemp.setText(String.format(Locale.getDefault(), "Макс.: %d° / Мин.: %d°", Math.round(today.day.maxtempC), Math.round(today.day.mintempC)));

        List<WeatherApiResponse.Hour> futureHours = new ArrayList<>();
        long now = data.location.localtimeEpoch;
        for (WeatherApiResponse.ForecastDay d : data.forecast.forecastday) for (WeatherApiResponse.Hour h : d.hour) if (h.timeEpoch >= now) futureHours.add(h);

        RecyclerView rvHourly = findViewById(R.id.rvHourlyForecast);
        rvHourly.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvHourly.setAdapter(new HourlyForecastAdapter(futureHours));

        RecyclerView rvDaily = findViewById(R.id.rvDailyForecast);
        rvDaily.setLayoutManager(new LinearLayoutManager(this));
        rvDaily.setAdapter(new DailyForecastAdapter(data.forecast.forecastday));

        sunMoonArcView.updateData(today.astro.sunrise, today.astro.sunset);
        tvSunriseTime.setText(SunMoonArcView.formatTo24h(today.astro.sunrise));
        tvSunsetTime.setText(SunMoonArcView.formatTo24h(today.astro.sunset));
        tvMoonriseTime.setText(SunMoonArcView.formatTo24h(today.astro.moonrise));
        tvMoonsetTime.setText(SunMoonArcView.formatTo24h(today.astro.moonset));

        setInfoCell(humidityCell, R.drawable.ic_info_humidity, "Влажность", data.current.humidity + " %");
        setInfoCell(feelsLikeCell, R.drawable.ic_info_feels_like, "Ощущение", Math.round(data.current.feelslikeC) + "°");
        setInfoCell(windSpeedCell, R.drawable.ic_info_wind_speed, "Ветер", convertKphToBeaufort(data.current.windKph) + " б.");
        setInfoCell(windDirCell, R.drawable.ic_info_wind_dir, "Направл.", convertWindDirection(data.current.windDir));
        setInfoCell(uvIndexCell, R.drawable.ic_info_uv, "УФ", getUvIndexDescription(data.current.uv));
        setInfoCell(pressureCell, R.drawable.ic_info_pressure, "Давление", Math.round(data.current.pressureMb) + " гПа");
        setInfoCell(cloudinessCell, R.drawable.ic_info_cloudiness, "Облака", data.current.cloud + " %");
        setInfoCell(visibilityCell, R.drawable.ic_info_visibility, "Видимость", Math.round(data.current.visKm) + " км");
    }

    private void setInfoCell(View cell, int icon, String title, String value) {
        if (cell != null) {
            ((ImageView) cell.findViewById(R.id.ivInfoIcon)).setImageResource(icon);
            ((TextView) cell.findViewById(R.id.tvInfoTitle)).setText(title);
            ((TextView) cell.findViewById(R.id.tvInfoValue)).setText(value);
        }
    }
    private String convertWindDirection(String d) { return d.replace("N", "С").replace("S", "Ю").replace("E", "В").replace("W", "З"); }
    private String getUvIndexDescription(float uv) { return uv <= 2 ? "Низкий" : uv <= 5 ? "Средний" : uv <= 7 ? "Высокий" : "Оч. высокий"; }
    private int convertKphToBeaufort(float k) { return k<1?0:k<=5?1:k<=11?2:k<=19?3:k<=28?4:k<=38?5:k<=49?6:k<=61?7:k<=74?8:k<=88?9:k<=102?10:k<=117?11:12; }
}