package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class FishSpeciesAdapter extends RecyclerView.Adapter<FishSpeciesAdapter.FishViewHolder> implements Filterable {

    private final List<String> fishListFull;
    private List<String> fishListFiltered;
    private final OnFishClickListener listener;

    public interface OnFishClickListener {
        void onFishClick(String fishName);
    }

    public FishSpeciesAdapter(List<String> fishList, OnFishClickListener listener) {
        this.fishListFull = new ArrayList<>(fishList);
        this.fishListFiltered = new ArrayList<>(fishList);
        this.listener = listener;
    }

    @NonNull
    @Override
    public FishViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_1, parent, false);
        return new FishViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FishViewHolder holder, int position) {
        String fishName = fishListFiltered.get(position);
        holder.bind(fishName, listener);
    }

    @Override
    public int getItemCount() {
        return fishListFiltered.size();
    }

    @Override
    public Filter getFilter() {
        return fishFilter;
    }

    private final Filter fishFilter = new Filter() {
        @Override
        protected FilterResults performFiltering(CharSequence constraint) {
            List<String> filteredList = new ArrayList<>();
            if (constraint == null || constraint.length() == 0) {
                filteredList.addAll(fishListFull);
            } else {
                String filterPattern = constraint.toString().toLowerCase().trim();
                for (String item : fishListFull) {
                    if (item.toLowerCase().contains(filterPattern)) {
                        filteredList.add(item);
                    }
                }
            }
            FilterResults results = new FilterResults();
            results.values = filteredList;
            return results;
        }

        @Override
        protected void publishResults(CharSequence constraint, FilterResults results) {
            fishListFiltered.clear();
            fishListFiltered.addAll((List) results.values);
            notifyDataSetChanged();
        }
    };

    static class FishViewHolder extends RecyclerView.ViewHolder {
        TextView tvFishName;

        public FishViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFishName = itemView.findViewById(android.R.id.text1);
        }

        public void bind(final String fishName, final OnFishClickListener listener) {
            tvFishName.setText(fishName);
            itemView.setOnClickListener(v -> listener.onFishClick(fishName));
        }
    }
}