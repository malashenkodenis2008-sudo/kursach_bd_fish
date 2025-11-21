package com.flashden.kursachmobilebd;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.List;

public class FishGuideAdapter extends RecyclerView.Adapter<FishGuideAdapter.FishViewHolder> {

    private final Context context;
    private List<FishInfo> fishList;

    public FishGuideAdapter(Context context) {
        this.context = context;
        this.fishList = new ArrayList<>();
    }

    public void updateData(List<FishInfo> newFishList) {
        this.fishList.clear();
        this.fishList.addAll(newFishList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public FishViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_fish_guide_card, parent, false);
        return new FishViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FishViewHolder holder, int position) {
        FishInfo fish = fishList.get(position);
        holder.bind(fish);
    }

    @Override
    public int getItemCount() {
        return fishList.size();
    }

    class FishViewHolder extends RecyclerView.ViewHolder {
        ImageView ivFishImage;
        TextView tvLatinName, tvCommonName, tvSpawningInfo, tvDiet, tvMaxLength, tvMaxWeight, tvLifeSpan, tvCalories, tvProtein, tvFat, tvRoeSize;

        public FishViewHolder(@NonNull View itemView) {
            super(itemView);
            ivFishImage = itemView.findViewById(R.id.ivFishImage);
            tvLatinName = itemView.findViewById(R.id.tvLatinName);
            tvCommonName = itemView.findViewById(R.id.tvCommonName);
            tvSpawningInfo = itemView.findViewById(R.id.tvSpawningInfo);
            tvDiet = itemView.findViewById(R.id.tvDiet);
            tvMaxLength = itemView.findViewById(R.id.tvMaxLength);
            tvMaxWeight = itemView.findViewById(R.id.tvMaxWeight);
            tvLifeSpan = itemView.findViewById(R.id.tvLifeSpan);
            tvCalories = itemView.findViewById(R.id.tvCalories);
            tvProtein = itemView.findViewById(R.id.tvProtein);
            tvFat = itemView.findViewById(R.id.tvFat);
            tvRoeSize = itemView.findViewById(R.id.tvRoeSize);
        }

        void bind(final FishInfo fish) {
            tvLatinName.setText(fish.latinName);
            tvCommonName.setText(fish.commonName);
            tvSpawningInfo.setText(fish.spawningInfo);
            tvDiet.setText(fish.diet);
            tvMaxLength.setText(fish.maxLength);
            tvMaxWeight.setText(fish.maxWeight);
            tvLifeSpan.setText(fish.lifeSpan);
            tvCalories.setText(fish.calories);
            tvProtein.setText(fish.protein);
            tvFat.setText(fish.fat);
            tvRoeSize.setText(fish.roeSize);

            if (fish.imageName != null && !fish.imageName.isEmpty()) {
                int imageResId = context.getResources().getIdentifier(fish.imageName, "drawable", context.getPackageName());
                Glide.with(context)
                        .load(imageResId)
                        .placeholder(R.drawable.ic_fish_placeholder_gray)
                        .into(ivFishImage);
            } else {
                ivFishImage.setImageResource(R.drawable.ic_fish_placeholder_gray);
            }

            itemView.setOnClickListener(v -> {
                Intent intent = new Intent(context, FishDetailActivity.class);
                intent.putExtra(FishDetailActivity.EXTRA_FISH_NAME, fish.commonName);
                // ИСПРАВЛЕНИЕ: Передаем имя файла картинки
                intent.putExtra(FishDetailActivity.EXTRA_FISH_IMAGE_NAME, fish.imageName);
                context.startActivity(intent);
            });
        }
    }
}