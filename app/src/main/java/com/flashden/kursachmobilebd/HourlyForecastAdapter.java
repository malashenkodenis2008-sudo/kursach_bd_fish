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

public class HourlyForecastAdapter extends RecyclerView.Adapter<HourlyForecastAdapter.ViewHolder> {
    private final List<WeatherApiResponse.Hour> hourlyData;

    public HourlyForecastAdapter(List<WeatherApiResponse.Hour> hourlyData) {
        this.hourlyData = hourlyData;
    }


    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_hourly_forecast, parent, false);
        return new ViewHolder(view);
    }


    public void onBindViewHolder(ViewHolder holder, int position) {

        WeatherApiResponse.Hour hourData = hourlyData.get(position);

        Date date = new Date(hourData.timeEpoch * 1000L);
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:00", Locale.getDefault());

        if (position == 0) {
            holder.tvTime.setText("Сейчас");
        } else {
            holder.tvTime.setText(timeFormat.format(date));
        }

        String temperature = String.format(Locale.getDefault(), "%.0f°", hourData.tempC);
        holder.tvTemp.setText(temperature);

        String iconUrl = "https:" + hourData.condition.icon;
        Glide.with(holder.itemView.getContext()).load(iconUrl).into(holder.ivIcon);
    }

    public int getItemCount() {
        return hourlyData != null ? hourlyData.size() : 0;
    }
    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTime, tvTemp;
        ImageView ivIcon;
        public ViewHolder( View itemView) {
            super(itemView);
            tvTime = itemView.findViewById(R.id.tvHourTime);
            tvTemp = itemView.findViewById(R.id.tvHourTemp);
            ivIcon = itemView.findViewById(R.id.ivHourIcon);
        }
    }
}