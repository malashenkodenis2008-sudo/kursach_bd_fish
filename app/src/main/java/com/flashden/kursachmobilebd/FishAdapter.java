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

public class FishAdapter extends RecyclerView.Adapter<FishAdapter.FishViewHolder> {

    private final List<Fish> fishList;
    private final OnFishSelectedListener listener;

    public interface OnFishSelectedListener {
        void onFishSelected(Fish fish);
    }

    public FishAdapter(List<Fish> fishList, OnFishSelectedListener listener) {
        this.fishList = fishList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FishViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fish_selection, parent, false);
        return new FishViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FishViewHolder holder, int position) {
        Fish fish = fishList.get(position);
        holder.bind(fish, listener);
    }

    @Override
    public int getItemCount() {
        return fishList.size();
    }

    static class FishViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvFishName;
        private final ImageView ivFishIcon;

        public FishViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFishName = itemView.findViewById(R.id.tvFishName);
            ivFishIcon = itemView.findViewById(R.id.ivFishIcon);
        }

        public void bind(final Fish fish, final OnFishSelectedListener listener) {
            tvFishName.setText(fish.getName());


            Glide.with(itemView.getContext())
                    .load(fish.getImageResId()) // <-- Используем getImageResId()
                    .placeholder(R.drawable.ic_fish_placeholder_gray)
                    .error(R.drawable.ic_fish_placeholder_gray)
                    .into(ivFishIcon);

            itemView.setOnClickListener(v -> listener.onFishSelected(fish));
        }
    }
}