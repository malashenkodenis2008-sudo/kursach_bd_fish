package com.flashden.kursachmobilebd;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.style.CharacterStyle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.tasks.Task;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.model.TypeFilter;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.FetchPlaceResponse;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsResponse;
import com.google.android.libraries.places.api.net.PlacesClient;

import java.util.Collections;
import java.util.List;

public class MapSearchActivity extends AppCompatActivity {

    private static final String TAG = "MapSearchActivity";
    private PlacesClient placesClient;
    private AutocompleteSessionToken sessionToken;
    private PlacesAutoCompleteAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);
        // Включаем светлый вид системных иконок (часы, батарея)
        View decorView = getWindow().getDecorView();
        decorView.setSystemUiVisibility(decorView.getSystemUiVisibility() | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);


        setContentView(R.layout.activity_map_search);

        Toolbar toolbar = findViewById(R.id.toolbar_search);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Инициализация Places API
        if (!Places.isInitialized()) {
            // Используйте ваш API ключ из манифеста или напрямую
            String apiKey = "AIzaSyAOMAJ1qqKN2lj6CdAWeIV16-v7OppHA5s";
            Places.initialize(getApplicationContext(), apiKey);
        }
        placesClient = Places.createClient(this);
        sessionToken = AutocompleteSessionToken.newInstance();

        RecyclerView recyclerView = findViewById(R.id.recycler_view_places);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PlacesAutoCompleteAdapter(prediction -> {
            fetchPlaceDetails(prediction.getPlaceId());
        });
        recyclerView.setAdapter(adapter);

        SearchView searchView = findViewById(R.id.search_view);
        searchView.requestFocus();
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                if (newText.length() > 1) {
                    getAutocompletePredictions(newText);
                } else {
                    adapter.setPredictions(Collections.emptyList());
                }
                return true;
            }
        });
    }

    private void getAutocompletePredictions(String query) {
        FindAutocompletePredictionsRequest request = FindAutocompletePredictionsRequest.builder()
                .setSessionToken(sessionToken)
                .setCountry("BY") // Ограничиваем поиск Беларусью, можно убрать или поменять
                .setTypeFilter(TypeFilter.CITIES) // Искать города
                .setQuery(query)
                .build();

        placesClient.findAutocompletePredictions(request).addOnSuccessListener(response -> {
            adapter.setPredictions(response.getAutocompletePredictions());
        }).addOnFailureListener(e -> {
            Log.e(TAG, "Autocomplete prediction error", e);
        });
    }

    private void fetchPlaceDetails(String placeId) {
        List<Place.Field> placeFields = Collections.singletonList(Place.Field.LAT_LNG);
        FetchPlaceRequest request = FetchPlaceRequest.newInstance(placeId, placeFields);

        placesClient.fetchPlace(request).addOnSuccessListener((response) -> {
            Place place = response.getPlace();
            LatLng latLng = place.getLatLng();
            if (latLng != null) {
                Intent resultIntent = new Intent();
                resultIntent.putExtra("place_latlng", latLng);
                setResult(Activity.RESULT_OK, resultIntent);
                finish();
            }
        }).addOnFailureListener((exception) -> {
            Log.e(TAG, "Place not found: " + exception.getMessage());
            Toast.makeText(this, "Не удалось получить координаты места", Toast.LENGTH_SHORT).show();
        });
    }

    // --- Адаптер для RecyclerView ---
    static class PlacesAutoCompleteAdapter extends RecyclerView.Adapter<PlacesAutoCompleteAdapter.PredictionViewHolder> {
        private List<AutocompletePrediction> predictions = Collections.emptyList();
        private final OnPlaceClickListener listener;

        public interface OnPlaceClickListener {
            void onPlaceClicked(AutocompletePrediction prediction);
        }

        PlacesAutoCompleteAdapter(OnPlaceClickListener listener) {
            this.listener = listener;
        }

        public void setPredictions(List<AutocompletePrediction> predictions) {
            this.predictions = predictions;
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
            AutocompletePrediction prediction = predictions.get(position);
            holder.primaryText.setText(prediction.getPrimaryText(null));
            holder.secondaryText.setText(prediction.getSecondaryText(null));
            holder.itemView.setOnClickListener(v -> listener.onPlaceClicked(prediction));
        }

        @Override
        public int getItemCount() {
            return predictions.size();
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