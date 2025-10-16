package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FishingLocationAdapter extends RecyclerView.Adapter<FishingLocationAdapter.LocationViewHolder> {

    private List<String> cityList;
    private final OnCityClickListener clickListener;
    private final WeatherService weatherService;
    private final String apiKey;

    public interface OnCityClickListener {
        void onCitySelected(String selectedCity);
    }

    public FishingLocationAdapter(List<String> cityList, WeatherService weatherService, String apiKey, OnCityClickListener listener) {
        this.cityList = cityList;
        this.clickListener = listener;
        this.weatherService = weatherService;
        this.apiKey = apiKey;
    }

    public void updateCities(List<String> newCities) {
        this.cityList = newCities;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LocationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Используем новый макет item_fishing_location_card
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fishing_location_card, parent, false);
        return new LocationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LocationViewHolder holder, int position) {
        String city = cityList.get(position);
        holder.tvCityName.setText(city);
        holder.tvCityTemp.setText("..°");
        holder.tvCityCondition.setText("Загрузка...");
        holder.tvCityMinMax.setText("");
        holder.ivWeatherIcon.setImageResource(R.drawable.ic_cloudy);

        weatherService.getForecast(apiKey, city, 1, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    WeatherApiResponse data = response.body();
                    holder.tvCityTemp.setText(String.format(Locale.getDefault(), "%.0f°", data.current.tempC));
                    holder.tvCityCondition.setText(data.current.condition.text);

                    WeatherApiResponse.ForecastDay today = data.forecast.forecastday.get(0);
                    String minMaxTempText = String.format(Locale.getDefault(), "Макс: %.0f° / Мин: %.0f°", today.day.maxtempC, today.day.mintempC);
                    holder.tvCityMinMax.setText(minMaxTempText);

                    String iconUrl = "https:" + data.current.condition.icon;
                    Glide.with(holder.itemView.getContext()).load(iconUrl).into(holder.ivWeatherIcon);
                } else {
                    holder.tvCityCondition.setText("Ошибка данных");
                }
            }

            @Override
            public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {
                holder.tvCityCondition.setText("Ошибка сети");
            }
        });

        holder.itemView.setOnClickListener(v -> clickListener.onCitySelected(city));
    }

    @Override
    public int getItemCount() {
        return cityList != null ? cityList.size() : 0;
    }

    public String getCityAt(int position) {
        return cityList.get(position);
    }

    public static class LocationViewHolder extends RecyclerView.ViewHolder {
        TextView tvCityName, tvCityCondition, tvCityTemp, tvCityMinMax;
        ImageView ivWeatherIcon;

        public LocationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCityName = itemView.findViewById(R.id.tvCityName);
            tvCityCondition = itemView.findViewById(R.id.tvCityCondition);
            tvCityTemp = itemView.findViewById(R.id.tvCityTemp);
            tvCityMinMax = itemView.findViewById(R.id.tvCityMinMax);
            ivWeatherIcon = itemView.findViewById(R.id.ivWeatherIcon);
        }
    }
}