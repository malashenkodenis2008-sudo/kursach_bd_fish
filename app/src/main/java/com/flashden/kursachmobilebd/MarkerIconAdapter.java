package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class MarkerIconAdapter extends RecyclerView.Adapter<MarkerIconAdapter.IconViewHolder> {

    private final List<MarkerIcon> iconList;
    private int selectedPosition = RecyclerView.NO_POSITION;
    private final OnIconClickListener listener;

    public interface OnIconClickListener {
        void onIconClick(int position);
    }

    public MarkerIconAdapter(List<MarkerIcon> iconList, OnIconClickListener listener) {
        this.iconList = iconList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public IconViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_marker_icon, parent, false);
        return new IconViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IconViewHolder holder, int position) {
        MarkerIcon markerIcon = iconList.get(position);
        holder.iconName.setText(markerIcon.getName());
        holder.iconImage.setImageResource(markerIcon.getIconResId());
        holder.itemView.setSelected(selectedPosition == position);
    }

    @Override
    public int getItemCount() {
        return iconList.size();
    }

    public int getSelectedPosition() {
        return selectedPosition;
    }

    // <-- НОВЫЙ МЕТОД, КОТОРЫЙ Я ЗАБЫЛ ДОБАВИТЬ -->
    public void setSelectedPosition(int position) {
        if (position >= 0 && position < iconList.size()) {
            notifyItemChanged(selectedPosition);
            selectedPosition = position;
            notifyItemChanged(selectedPosition);
        }
    }


    public void clearSelection() {
        int oldPosition = selectedPosition;
        selectedPosition = RecyclerView.NO_POSITION;
        if (oldPosition != -1) {
            notifyItemChanged(oldPosition);
        }
    }

    class IconViewHolder extends RecyclerView.ViewHolder {
        ImageView iconImage;
        TextView iconName;

        public IconViewHolder(@NonNull View itemView) {
            super(itemView);
            iconImage = itemView.findViewById(R.id.iv_icon);
            iconName = itemView.findViewById(R.id.tv_name);

            itemView.setOnClickListener(v -> {
                if (getAdapterPosition() == RecyclerView.NO_POSITION) return;

                notifyItemChanged(selectedPosition);
                selectedPosition = getAdapterPosition();
                notifyItemChanged(selectedPosition);

                listener.onIconClick(selectedPosition);
            });
        }
    }
}