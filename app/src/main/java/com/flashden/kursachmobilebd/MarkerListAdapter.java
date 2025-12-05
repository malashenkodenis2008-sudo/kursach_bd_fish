package com.flashden.kursachmobilebd;

import android.location.Location;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class MarkerListAdapter extends RecyclerView.Adapter<MarkerListAdapter.MarkerViewHolder> {

    private final List<CustomMarkerData> markerList;
    private final Location currentLocation;
    private final OnMarkerFindClickListener listener;

    public interface OnMarkerFindClickListener {
        void onFindClick(CustomMarkerData markerData);
    }

    public MarkerListAdapter(List<CustomMarkerData> markerList, Location currentLocation, OnMarkerFindClickListener listener) {
        this.markerList = markerList;
        this.currentLocation = currentLocation;
        this.listener = listener;
    }

    @NonNull
    @Override
    public MarkerViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_marker_in_list, parent, false);
        return new MarkerViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MarkerViewHolder holder, int position) {
        CustomMarkerData data = markerList.get(position);
        holder.bind(data, currentLocation, listener);
    }

    @Override
    public int getItemCount() {
        return markerList.size();
    }

    static class MarkerViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDate, tvLat, tvLng, tvDistance, tvComment;
        LinearLayout layoutComment;
        Button btnFind;

        public MarkerViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_list_item_title);
            tvDate = itemView.findViewById(R.id.tv_list_item_date);
            tvLat = itemView.findViewById(R.id.tv_list_item_lat);
            tvLng = itemView.findViewById(R.id.tv_list_item_lng);
            tvDistance = itemView.findViewById(R.id.tv_list_item_distance);
            tvComment = itemView.findViewById(R.id.tv_list_item_comment);
            layoutComment = itemView.findViewById(R.id.layout_list_item_comment);
            btnFind = itemView.findViewById(R.id.btn_find_on_map);
        }

        void bind(final CustomMarkerData data, Location currentLocation, final OnMarkerFindClickListener listener) {
            tvTitle.setText(data.getTitle());
            tvLat.setText(String.format(Locale.getDefault(), "%.6f", data.getPosition().getLatitude()));
            tvLng.setText(String.format(Locale.getDefault(), "%.6f", data.getPosition().getLongitude()));

            if (data.getCreationDate() != null) {
                SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yy - HH:mm", Locale.getDefault());
                tvDate.setText(sdf.format(data.getCreationDate()));
            } else {
                tvDate.setText("Неизвестно");
            }

            if (TextUtils.isEmpty(data.getSnippet())) {
                layoutComment.setVisibility(View.GONE);
            } else {
                layoutComment.setVisibility(View.VISIBLE);
                tvComment.setText(data.getSnippet());
            }

            if (currentLocation != null) {
                float[] results = new float[1];
                Location.distanceBetween(currentLocation.getLatitude(), currentLocation.getLongitude(),
                        data.getPosition().getLatitude(), data.getPosition().getLongitude(), results);
                float distanceInMeters = results[0];

                if (distanceInMeters > 1000) {
                    tvDistance.setText(String.format(Locale.getDefault(), "%.1f км", distanceInMeters / 1000));
                } else {
                    tvDistance.setText(String.format(Locale.getDefault(), "%.0f м", distanceInMeters));
                }
            } else {
                tvDistance.setText("Неизвестно");
            }

            btnFind.setOnClickListener(v -> listener.onFindClick(data));
        }
    }
}