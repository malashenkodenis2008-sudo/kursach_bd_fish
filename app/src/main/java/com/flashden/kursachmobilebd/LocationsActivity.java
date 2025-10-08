package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class LocationsActivity extends AppCompatActivity implements CityAdapter.OnCityClickListener {

    private static final String API_KEY = "16371dcec771470799874017252909";

    private RecyclerView rvUserCities;
    private Button btnAddCity;
    private ImageButton btnBack;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private final List<String> cityList = new ArrayList<>();
    private CityAdapter cityAdapter;
    private WeatherService weatherService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // =======================================================
        //     ВОТ ОНО - ГЛАВНОЕ ИСПРАВЛЕНИЕ!
        //     Делаем этот экран тоже "безрамочным".
        // =======================================================
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);

        setContentView(R.layout.activity_locations);

        // Делаем навигационную панель прозрачной
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        // Обрабатываем отступы для системных панелей
        View root = findViewById(R.id.locations_root);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                v.setPadding(0, topInset, 0, bottomInset);
                return insets;
            });
        }


        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        initApi();

        rvUserCities = findViewById(R.id.rvUserCities);
        btnAddCity = findViewById(R.id.btnAddCity);
        btnBack = findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v -> finish());
        rvUserCities.setLayoutManager(new LinearLayoutManager(this));

        cityAdapter = new CityAdapter(cityList, weatherService, API_KEY, this);
        rvUserCities.setAdapter(cityAdapter);

        loadCitiesFromFirebase();
        btnAddCity.setOnClickListener(v -> showAddCityDialog());

        setupSwipeToDelete();
    }

    private void initApi() {
        Retrofit retrofit = new Retrofit.Builder().baseUrl(WeatherService.BASE_URL).addConverterFactory(GsonConverterFactory.create()).build();
        weatherService = retrofit.create(WeatherService.class);
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) { return false; }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                String cityToRemove = cityAdapter.getCityAt(position);
                cityList.remove(position);
                cityAdapter.notifyItemRemoved(position);
                removeCityFromFirebase(cityToRemove);
            }
        };
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(rvUserCities);
    }

    private void loadCitiesFromFirebase() {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("user_cities").document(uid).get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists()) {
                List<String> cities = (List<String>) documentSnapshot.get("cities");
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
        View dialogView = inflater.inflate(R.layout.dialog_add_city_custom_dark, null);
        builder.setView(dialogView);

        final EditText input = dialogView.findViewById(R.id.et_input_city);
        Button btnCancel = dialogView.findViewById(R.id.btn_dialog_cancel);
        Button btnAdd = dialogView.findViewById(R.id.btn_dialog_add);

        final AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());

        btnAdd.setOnClickListener(v -> {
            String cityName = input.getText().toString().trim();
            if (!cityName.isEmpty()) {
                validateAndAddCity(cityName);
            }
            dialog.dismiss();
        });

        dialog.show();
    }

    private void validateAndAddCity(String cityName) {
        weatherService.getForecast(API_KEY, cityName, 1, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String returnedCityName = response.body().location.name;
                    if (cityName.equalsIgnoreCase(returnedCityName)) {
                        addCityToFirebase(cityName);
                    } else {
                        Toast.makeText(LocationsActivity.this, "Город '" + cityName + "' не найден. Может, вы имели в виду '" + returnedCityName + "'?", Toast.LENGTH_LONG).show();
                    }
                } else {
                    Toast.makeText(LocationsActivity.this, "Город '" + cityName + "' не найден", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {
                Toast.makeText(LocationsActivity.this, "Ошибка сети", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void addCityToFirebase(String cityName) {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        DocumentReference docRef = db.collection("user_cities").document(uid);
        if (cityList.contains(cityName)) {
            Toast.makeText(this, "Этот город уже в списке", Toast.LENGTH_SHORT).show();
            return;
        }
        cityList.add(cityName);
        Map<String, Object> data = new HashMap<>();
        data.put("cities", cityList);
        data.put("username", Objects.requireNonNull(mAuth.getCurrentUser().getEmail()).split("@")[0]);
        data.put("lastSelectedCity", cityName);
        docRef.set(data).addOnSuccessListener(aVoid -> {
            Toast.makeText(LocationsActivity.this, cityName + " добавлен.", Toast.LENGTH_SHORT).show();
            cityAdapter.updateCities(cityList);
        });
    }

    private void removeCityFromFirebase(String cityName) {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        DocumentReference docRef = db.collection("user_cities").document(uid);
        docRef.update("cities", cityList)
                .addOnSuccessListener(aVoid -> Toast.makeText(LocationsActivity.this, cityName + " удален", Toast.LENGTH_SHORT).show())
                .addOnFailureListener(e -> Toast.makeText(LocationsActivity.this, "Ошибка удаления", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onCitySelected(String selectedCity) {
        if (mAuth.getCurrentUser() == null) return;
        String uid = mAuth.getCurrentUser().getUid();
        db.collection("user_cities").document(uid)
                .update("lastSelectedCity", selectedCity)
                .addOnSuccessListener(aVoid -> {
                    Intent resultIntent = new Intent();
                    resultIntent.putExtra("selected_city", selectedCity);
                    setResult(RESULT_OK, resultIntent);
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(LocationsActivity.this, "Ошибка выбора города", Toast.LENGTH_SHORT).show());
    }
}