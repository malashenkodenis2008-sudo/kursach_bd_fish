package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class LocationAdapter extends RecyclerView.Adapter<LocationAdapter.LocationViewHolder> {

    private final List<String> locationList;
    private final OnLocationClickListener listener;

    public interface OnLocationClickListener {
        void onLocationClick(String locationName);
    }

    public LocationAdapter(List<String> locationList, OnLocationClickListener listener) {
        this.locationList = locationList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public LocationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
        return new LocationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LocationViewHolder holder, int position) {
        holder.bind(locationList.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return locationList.size();
    }

    static class LocationViewHolder extends RecyclerView.ViewHolder {
        TextView tvLocationName;

        public LocationViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLocationName = itemView.findViewById(android.R.id.text1);
        }

        public void bind(final String locationName, final OnLocationClickListener listener) {
            tvLocationName.setText(locationName);
            // Устанавливаем цвет текста, чтобы было видно на белом фоне
            tvLocationName.setTextColor(itemView.getContext().getResources().getColor(android.R.color.black));
            itemView.setOnClickListener(v -> listener.onLocationClick(locationName));
        }
    }
}