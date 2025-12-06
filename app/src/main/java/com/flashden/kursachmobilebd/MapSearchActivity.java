package com.flashden.kursachmobilebd;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Query;

public class MapSearchActivity extends BaseActivity {

    private static final String TAG = "MapSearchActivity";
    private NominatimService nominatimService;
    private PlacesAutoCompleteAdapter adapter;

    // Хендлер для задержки поиска при вводе текста
    private final Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Настройка внешнего вида: белый статус бар с темными иконками
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(decorView.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        setContentView(R.layout.activity_map_search);

        Toolbar toolbar = findViewById(R.id.toolbar_search);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Настраиваем Retrofit для OSM Nominatim (Поиск мест)
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://nominatim.openstreetmap.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        nominatimService = retrofit.create(NominatimService.class);

        RecyclerView recyclerView = findViewById(R.id.recycler_view_places);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Инициализация адаптера с обработкой клика по результату
        adapter = new PlacesAutoCompleteAdapter(place -> {
            Intent resultIntent = new Intent();
            try {
                // Передаем координаты обратно в MapActivity
                double[] coords = {Double.parseDouble(place.lat), Double.parseDouble(place.lon)};
                resultIntent.putExtra("place_coords", coords);
                setResult(Activity.RESULT_OK, resultIntent);
                finish();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Ошибка координат места", Toast.LENGTH_SHORT).show();
            }
        });
        recyclerView.setAdapter(adapter);

        SearchView searchView = findViewById(R.id.search_view);
        searchView.requestFocus(); // Сразу фокус на поле ввода

        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                // Если нажали кнопку поиска на клавиатуре - ищем сразу
                searchHandler.removeCallbacks(searchRunnable); // Отменяем отложенный поиск
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // Если текст изменился (пользователь печатает)

                // 1. Отменяем предыдущий запланированный поиск
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }

                // 2. Если текст пустой, очищаем список
                if (newText.isEmpty()) {
                    adapter.setPlaces(Collections.emptyList());
                    return true;
                }

                // 3. Создаем новую задачу поиска
                searchRunnable = () -> performSearch(newText);

                // 4. Запускаем её с задержкой 600мс (чтобы не отправлять запрос на каждую букву)
                searchHandler.postDelayed(searchRunnable, 600);

                return true;
            }
        });
    }

    private void performSearch(String query) {
        if (query.length() < 2) return; // Не ищем слишком короткие слова

        String userAgent = getPackageName();

        // ДОБАВЛЕНО: "ru" в параметрах вызова для русского языка
        nominatimService.search(query, "json", 1, 10, userAgent, "ru").enqueue(new Callback<List<NominatimPlace>>() {
            @Override
            public void onResponse(Call<List<NominatimPlace>> call, Response<List<NominatimPlace>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    // Обновляем список результатов
                    adapter.setPlaces(response.body());
                } else {
                    // Если ошибка или пусто
                    Log.e(TAG, "Ошибка поиска: " + response.code());
                }
            }

            @Override
            public void onFailure(Call<List<NominatimPlace>> call, Throwable t) {
                Log.e(TAG, "Ошибка сети при поиске", t);
            }
        });
    }

    // --- API Интерфейс ---
    interface NominatimService {
        @GET("search")
        Call<List<NominatimPlace>> search(
                @Query("q") String query,
                @Query("format") String format,
                @Query("addressdetails") int addressDetails,
                @Query("limit") int limit,
                @Header("User-Agent") String userAgent,
                @Header("Accept-Language") String language // <--- ДОБАВЛЕН ЗАГОЛОВОК ЯЗЫКА
        );
    }

    // --- Модель данных ---
    static class NominatimPlace {
        @SerializedName("display_name")
        String displayName;
        String lat;
        String lon;
    }

    // --- Адаптер списка ---
    static class PlacesAutoCompleteAdapter extends RecyclerView.Adapter<PlacesAutoCompleteAdapter.PredictionViewHolder> {
        private List<NominatimPlace> places = Collections.emptyList();
        private final OnPlaceClickListener listener;

        public interface OnPlaceClickListener {
            void onPlaceClicked(NominatimPlace place);
        }

        PlacesAutoCompleteAdapter(OnPlaceClickListener listener) {
            this.listener = listener;
        }

        public void setPlaces(List<NominatimPlace> places) {
            this.places = places;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public PredictionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // Используем стандартный макет элемента
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_place_prediction, parent, false);
            return new PredictionViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PredictionViewHolder holder, int position) {
            NominatimPlace place = places.get(position);

            // Разбиваем длинный адрес на заголовок и подзаголовок для красоты
            String fullAddress = place.displayName;
            String[] parts = fullAddress.split(",", 2);

            holder.primaryText.setText(parts[0].trim()); // Название (например, Минск)
            holder.primaryText.setTextColor(Color.BLACK); // Принудительно черный цвет

            if (parts.length > 1) {
                holder.secondaryText.setText(parts[1].trim()); // Страна, область
                holder.secondaryText.setTextColor(Color.GRAY);
            } else {
                holder.secondaryText.setText("");
            }

            holder.itemView.setOnClickListener(v -> listener.onPlaceClicked(place));
        }

        @Override
        public int getItemCount() {
            return places.size();
        }

        static class PredictionViewHolder extends RecyclerView.ViewHolder {
            TextView primaryText, secondaryText;

            PredictionViewHolder(@NonNull View itemView) {
                super(itemView);
                primaryText = itemView.findViewById(R.id.text_primary);
                secondaryText = itemView.findViewById(R.id.text_secondary);
            }
        }
    }
}