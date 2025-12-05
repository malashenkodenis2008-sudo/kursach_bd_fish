package com.flashden.kursachmobilebd;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        // Делаем иконки статус бара темными, так как фон белый
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(decorView.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        setContentView(R.layout.activity_map_search);

        Toolbar toolbar = findViewById(R.id.toolbar_search);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Настраиваем Retrofit для OSM Nominatim
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("https://nominatim.openstreetmap.org/")
                .addConverterFactory(GsonConverterFactory.create())
                .build();
        nominatimService = retrofit.create(NominatimService.class);

        RecyclerView recyclerView = findViewById(R.id.recycler_view_places);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PlacesAutoCompleteAdapter(place -> {
            // Возвращаем результат в MapActivity
            Intent resultIntent = new Intent();
            // Передаем double[] {lat, lon}
            try {
                double[] coords = {Double.parseDouble(place.lat), Double.parseDouble(place.lon)};
                resultIntent.putExtra("place_coords", coords);
                setResult(Activity.RESULT_OK, resultIntent);
                finish();
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Ошибка координат", Toast.LENGTH_SHORT).show();
            }
        });
        recyclerView.setAdapter(adapter);

        SearchView searchView = findViewById(R.id.search_view);
        searchView.requestFocus();
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                performSearch(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                // Чтобы не спамить запросами, ищем только по нажатию Enter
                return false;
            }
        });
    }

    private void performSearch(String query) {
        if (query.length() < 2) return;

        // ИСПРАВЛЕНО: Вместо BuildConfig используем getPackageName()
        String userAgent = getPackageName();

        // "q" - запрос, "format" - json, "addressdetails" - 1, "countrycodes" - "by" (Беларусь), "limit" - 5
        nominatimService.search(query, "json", 1, "by", 5, userAgent).enqueue(new Callback<List<NominatimPlace>>() {
            @Override
            public void onResponse(Call<List<NominatimPlace>> call, Response<List<NominatimPlace>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    adapter.setPlaces(response.body());
                } else {
                    Toast.makeText(MapSearchActivity.this, "Ничего не найдено", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<List<NominatimPlace>> call, Throwable t) {
                Log.e(TAG, "Ошибка поиска", t);
                Toast.makeText(MapSearchActivity.this, "Ошибка поиска: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    // --- Интерфейс API Nominatim ---
    interface NominatimService {
        @GET("search")
        Call<List<NominatimPlace>> search(
                @Query("q") String query,
                @Query("format") String format,
                @Query("addressdetails") int addressDetails,
                @Query("countrycodes") String countryCodes, // Ограничение по стране (by = Беларусь)
                @Query("limit") int limit,
                @Header("User-Agent") String userAgent
        );
    }

    // --- Модель данных OSM ---
    static class NominatimPlace {
        @SerializedName("display_name")
        String displayName;
        String lat;
        String lon;
    }

    // --- Адаптер ---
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
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_place_prediction, parent, false);
            return new PredictionViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PredictionViewHolder holder, int position) {
            NominatimPlace place = places.get(position);

            // Nominatim возвращает длинную строку адреса, разбиваем для красоты
            String fullAddress = place.displayName;
            String[] parts = fullAddress.split(",", 2);

            holder.primaryText.setText(parts[0].trim()); // Основное название

            if (parts.length > 1) {
                holder.secondaryText.setText(parts[1].trim()); // Детали адреса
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