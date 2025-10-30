package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

// Адаптер для отображения списка приманок
public class LureAdapter extends RecyclerView.Adapter<LureAdapter.LureViewHolder> {

    private final List<Lure> lureList;
    private final OnLureClickListener listener;

    public interface OnLureClickListener {
        void onLureClick(Lure lure);
    }

    public LureAdapter(List<Lure> lureList, OnLureClickListener listener) {
        this.lureList = lureList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public LureViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_lure, parent, false);
        return new LureViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull LureViewHolder holder, int position) {
        holder.bind(lureList.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return lureList.size();
    }

    static class LureViewHolder extends RecyclerView.ViewHolder {
        TextView tvLureName;
        ImageView ivLureImage;

        public LureViewHolder(@NonNull View itemView) {
            super(itemView);
            tvLureName = itemView.findViewById(R.id.tvLureName);
            ivLureImage = itemView.findViewById(R.id.ivLureImage);
        }

        public void bind(final Lure lure, final OnLureClickListener listener) {
            tvLureName.setText(lure.getName());
            ivLureImage.setImageResource(lure.getImageResId());
            itemView.setOnClickListener(v -> listener.onLureClick(lure));
        }
    }
}