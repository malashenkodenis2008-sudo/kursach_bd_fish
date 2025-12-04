package com.flashden.kursachmobilebd;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private static final String API_KEY = "0917d17824a14b14938155310252611";
    private static final String DEFAULT_CITY = "Минск";

    private ImageView ivFish;
    private TextView tvStatus;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private WeatherService weatherService;
    private UserDataManager userDataManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- ИСПРАВЛЕНИЕ ПОЛОС ---
        // 1. Растягиваем контент под системные бары
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        // 2. Устанавливаем цвет фона для статус-бара и навигации (такой же, как фон макета #1C263B)
        int backgroundColor = Color.parseColor("#1C263B");
        getWindow().setStatusBarColor(backgroundColor);
        getWindow().setNavigationBarColor(backgroundColor);

        // 3. (Опционально) Делаем иконки в статус-баре светлыми (так как фон темный)
        WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (insetsController != null) {
            insetsController.setAppearanceLightStatusBars(false); // false = белые иконки
            insetsController.setAppearanceLightNavigationBars(false);
        }
        // -------------------------

        setContentView(R.layout.activity_splash);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(WeatherService.BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        weatherService = retrofit.create(WeatherService.class);

        ivFish = findViewById(R.id.ivLoadingFish);
        tvStatus = findViewById(R.id.tvLoadingStatus);

        Animation rotation = AnimationUtils.loadAnimation(this, R.anim.rotate_fish);
        ivFish.startAnimation(rotation);

        new Handler(Looper.getMainLooper()).postDelayed(this::checkAuthAndLoadData, 1000);
    }

    private void checkAuthAndLoadData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            startActivity(new Intent(SplashActivity.this, LoginActivity.class));
            finish();
        } else {
            loadUserProfile(user);
        }
    }

    private void loadUserProfile(FirebaseUser user) {
        tvStatus.setText("Загрузка профиля...");
        userDataManager.setEmail(user.getEmail());

        db.collection("aditional_information_for_user").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String fName = documentSnapshot.getString("firstName");
                        String lName = documentSnapshot.getString("lastName");
                        String age = documentSnapshot.getString("age");
                        String gender = documentSnapshot.getString("gender");
                        String photoUrl = documentSnapshot.getString("profileImageUrl");

                        if (fName != null) userDataManager.setFirstName(fName);
                        if (lName != null) userDataManager.setLastName(lName);
                        if (age != null) userDataManager.setAge(age);
                        if (gender != null) userDataManager.setGender(gender);
                        if (photoUrl != null) userDataManager.setProfileImageUrl(photoUrl);
                    }
                    loadUsername(user);
                })
                .addOnFailureListener(e -> loadUsername(user));
    }

    private void loadUsername(FirebaseUser user) {
        db.collection("Users").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists()) {
                        String username = documentSnapshot.getString("username");
                        if (username != null) userDataManager.setUsername(username);
                    }
                    determineCityAndLoadWeather(user);
                })
                .addOnFailureListener(e -> determineCityAndLoadWeather(user));
    }

    private void determineCityAndLoadWeather(FirebaseUser user) {
        tvStatus.setText("Обновление прогноза...");
        db.collection("user_cities").document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    String cityToLoad = DEFAULT_CITY;
                    if (documentSnapshot.exists() && documentSnapshot.contains("cities")) {
                        List<String> cities = (List<String>) documentSnapshot.get("cities");
                        if (cities != null && !cities.isEmpty()) {
                            cityToLoad = cities.get(cities.size() - 1);
                        }
                    }
                    fetchWeather(cityToLoad);
                })
                .addOnFailureListener(e -> fetchWeather(DEFAULT_CITY));
    }

    private void fetchWeather(String city) {
        weatherService.getForecast(API_KEY, city, 7, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    goToMain(response.body());
                } else {
                    goToMain(null);
                }
            }
            @Override
            public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {
                goToMain(null);
            }
        });
    }

    private void goToMain(WeatherApiResponse weatherData) {
        tvStatus.setText("Готово!");
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        if (weatherData != null) {
            intent.putExtra("PRELOADED_WEATHER", weatherData);
        }
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}