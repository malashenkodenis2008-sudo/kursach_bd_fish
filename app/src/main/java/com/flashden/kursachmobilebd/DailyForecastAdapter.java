package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DailyForecastAdapter extends RecyclerView.Adapter<DailyForecastAdapter.ViewHolder> {
    private final List<WeatherApiResponse.ForecastDay> forecastDays;

    public DailyForecastAdapter(List<WeatherApiResponse.ForecastDay> forecastDays) {
        this.forecastDays = forecastDays;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_daily_forecast, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WeatherApiResponse.ForecastDay day = forecastDays.get(position);

        holder.tvDayName.setText(formatDayName(day.dateEpoch, position == 0));
        holder.tvMaxTemp.setText(String.format(Locale.getDefault(), "%.0f°", day.day.maxtempC));
        holder.tvMinTemp.setText(String.format(Locale.getDefault(), "%.0f°", day.day.mintempC));
        holder.tvWeatherDescription.setText(day.day.condition.text);


        String iconUrl = "https:" + day.day.condition.icon;
        Glide.with(holder.itemView.getContext())
                .load(iconUrl)
                .into(holder.ivWeatherIcon);
    }

    @Override
    public int getItemCount() {
        return forecastDays != null ? forecastDays.size() : 0;
    }

    private String formatDayName(long epoch, boolean isToday) {
        if (isToday) {
            return "Сегодня";
        }
        Date date = new Date(epoch * 1000L);
        SimpleDateFormat sdf = new SimpleDateFormat("EEE", new Locale("ru"));
        String day = sdf.format(date);
        return day.substring(0, 1).toUpperCase() + day.substring(1);
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDayName, tvWeatherDescription, tvMaxTemp, tvMinTemp;
        final ImageView ivWeatherIcon;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDayName = itemView.findViewById(R.id.tvDayName);
            ivWeatherIcon = itemView.findViewById(R.id.ivWeatherIcon);
            tvWeatherDescription = itemView.findViewById(R.id.tvWeatherDescription);
            tvMaxTemp = itemView.findViewById(R.id.tvMaxTemp);
            tvMinTemp = itemView.findViewById(R.id.tvMinTemp);
        }
    }
}