package com.flashden.kursachmobilebd;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class CalendarAdapter extends RecyclerView.Adapter<CalendarAdapter.CalendarViewHolder> {

    private final List<String> daysOfMonth;
    private final OnDayClickListener onDayClickListener;
    private int selectedDay;

    public interface OnDayClickListener {
        void onDayClick(String day);
    }

    public CalendarAdapter(List<String> daysOfMonth, int selectedDay, OnDayClickListener onDayClickListener) {
        this.daysOfMonth = daysOfMonth;
        this.selectedDay = selectedDay;
        this.onDayClickListener = onDayClickListener;
    }

    @NonNull
    @Override
    public CalendarViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
        return new CalendarViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CalendarViewHolder holder, int position) {
        String dayText = daysOfMonth.get(position);
        holder.tvDay.setText(dayText);

        if (!dayText.isEmpty()) {
            int day = Integer.parseInt(dayText);
            if (day == selectedDay) {
                holder.tvDay.setBackgroundResource(R.drawable.background_calendar_day_selected);
                holder.tvDay.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.white));
            } else {
                holder.tvDay.setBackgroundResource(android.R.color.transparent);
                holder.tvDay.setTextColor(holder.itemView.getContext().getResources().getColor(android.R.color.black));
            }
            holder.itemView.setOnClickListener(v -> onDayClickListener.onDayClick(dayText));
        } else {
            holder.tvDay.setBackgroundResource(android.R.color.transparent);
            holder.itemView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return daysOfMonth.size();
    }

    static class CalendarViewHolder extends RecyclerView.ViewHolder {
        TextView tvDay;
        public CalendarViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDay);
        }
    }
}