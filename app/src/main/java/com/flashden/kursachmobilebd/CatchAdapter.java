package com.flashden.kursachmobilebd;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CatchAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public static final int VIEW_TYPE_HEADER = 0; // Public для доступа из Activity
    public static final int VIEW_TYPE_CATCH = 1;

    private final Context context;
    private final List<Object> displayList = new ArrayList<>();

    private OnItemClickListener listener;

    public interface OnItemClickListener {
        void onItemClick(CatchRecord catchRecord);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public CatchAdapter(Context context) {
        this.context = context;
    }

    public void updateCatches(List<CatchRecord> catches) {
        displayList.clear();
        if (catches == null || catches.isEmpty()) {
            notifyDataSetChanged();
            return;
        }

        Map<String, List<CatchRecord>> groupedMap = new LinkedHashMap<>();
        SimpleDateFormat sdf = new SimpleDateFormat("LLLL yyyy", new Locale("ru"));

        for (CatchRecord record : catches) {
            String monthYear = sdf.format(record.getDateOfCapture());
            // Делаем первую букву заглавной
            monthYear = monthYear.substring(0, 1).toUpperCase() + monthYear.substring(1);

            if (!groupedMap.containsKey(monthYear)) {
                groupedMap.put(monthYear, new ArrayList<>());
            }
            groupedMap.get(monthYear).add(record);
        }

        for (String monthYear : groupedMap.keySet()) {
            displayList.add(monthYear);
            displayList.addAll(groupedMap.get(monthYear));
        }

        notifyDataSetChanged();
    }

    // Метод для получения объекта по позиции (для свайпа)
    public Object getItemAt(int position) {
        if (position >= 0 && position < displayList.size()) {
            return displayList.get(position);
        }
        return null;
    }

    // Метод для удаления элемента из списка (визуально)
    public void removeItem(int position) {
        if (position >= 0 && position < displayList.size()) {
            displayList.remove(position);
            notifyItemRemoved(position);
        }
    }

    // Проверка, пуст ли список (для отображения Empty State)
    public boolean isEmpty() {
        return displayList.isEmpty();
    }

    @Override
    public int getItemViewType(int position) {
        if (displayList.get(position) instanceof String) {
            return VIEW_TYPE_HEADER;
        } else {
            return VIEW_TYPE_CATCH;
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == VIEW_TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_month_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_catch_card, parent, false);
            return new CatchViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder.getItemViewType() == VIEW_TYPE_HEADER) {
            HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
            String headerText = (String) displayList.get(position);
            headerHolder.tvMonthHeader.setText(headerText);
        } else {
            CatchViewHolder catchHolder = (CatchViewHolder) holder;
            CatchRecord record = (CatchRecord) displayList.get(position);

            Glide.with(context)
                    .load(record.getImageUrl())
                    .placeholder(R.drawable.ic_fish_placeholder_gray)
                    .error(R.drawable.ic_fish_placeholder_gray)
                    .into(catchHolder.ivCatchImage);

            catchHolder.tvSpecies.setText(record.getSpecies());

            String details = String.format(Locale.getDefault(), "%s %.1f кг, %.2f м",
                    record.getPlace(), record.getWeight(), record.getLength());
            catchHolder.tvCatchDetails.setText(details);
        }
    }

    @Override
    public int getItemCount() {
        return displayList.size();
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvMonthHeader;
        HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMonthHeader = itemView.findViewById(R.id.tvMonthHeader);
        }
    }

    class CatchViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCatchImage;
        TextView tvSpecies;
        TextView tvCatchDetails;

        CatchViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCatchImage = itemView.findViewById(R.id.ivCatchImage);
            tvSpecies = itemView.findViewById(R.id.tvSpecies);
            tvCatchDetails = itemView.findViewById(R.id.tvCatchDetails);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (listener != null && position != RecyclerView.NO_POSITION) {
                    Object item = displayList.get(position);
                    if (item instanceof CatchRecord) {
                        listener.onItemClick((CatchRecord) item);
                    }
                }
            });
        }
    }
}