package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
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
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Transaction;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class SelectLocationActivity extends AppCompatActivity implements FishingLocationAdapter.OnCityClickListener {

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_select_location);

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        View root = findViewById(R.id.locations_root);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);
                findViewById(R.id.btnAddCity).setTranslationY(-bottomInset);
                rvUserCities.setPadding(0,0,0, bottomInset);
                return insets;
            });
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        initApi();

        rvUserCities = findViewById(R.id.rvUserCities);
        findViewById(R.id.btnAddCity).setOnClickListener(v -> showAddCityDialog());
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
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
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

        // <<< ВОТ ГЛАВНОЕ ИЗМЕНЕНИЕ: Используем новый макет dialog_add_city_fishing
        View dialogView = inflater.inflate(R.layout.dialog_add_city_fishing, null);
        builder.setView(dialogView);

        final EditText input = dialogView.findViewById(R.id.et_input_city);
        final AlertDialog dialog = builder.create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        dialogView.findViewById(R.id.btn_dialog_cancel).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_dialog_add).setOnClickListener(v -> {
            String cityName = input.getText().toString().trim();
            if (!cityName.isEmpty()) {
                validateAndAddCity(cityName);
            }
            dialog.dismiss();
        });

        // Тут можно будет добавить обработчики для кнопок GPS и Карты
        // dialogView.findViewById(R.id.btn_find_gps).setOnClickListener(...)
        // dialogView.findViewById(R.id.btn_find_map).setOnClickListener(...)

        dialog.show();
    }

    private void validateAndAddCity(String cityName) {
        weatherService.getForecast(API_KEY, cityName, 1, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    addCityToFirebase(cityName);
                } else {
                    Toast.makeText(SelectLocationActivity.this, "Город '" + cityName + "' не найден", Toast.LENGTH_SHORT).show();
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
                    throw new FirebaseFirestoreException("Документ-счетчик 'prognoz_klev_counter' не найден или поле 'last_id' отсутствует!", FirebaseFirestoreException.Code.ABORTED);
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
            Toast.makeText(SelectLocationActivity.this, "Ошибка добавления города: " + e.getMessage(), Toast.LENGTH_LONG).show();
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