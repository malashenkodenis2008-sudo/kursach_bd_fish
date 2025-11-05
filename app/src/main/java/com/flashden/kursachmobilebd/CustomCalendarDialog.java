package com.flashden.kursachmobilebd;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class CustomCalendarDialog extends DialogFragment {

    private TextView tvCurrentMonthYear, tvSelectedYear, tvSelectedDate;
    private RecyclerView rvCalendarGrid;
    private Calendar currentCalendar;
    private Calendar selectedDate;

    private OnDateSetListener mListener;

    public interface OnDateSetListener {
        void onDateSet(int year, int month, int day);
    }

    public static CustomCalendarDialog newInstance(long initialDate) {
        CustomCalendarDialog dialog = new CustomCalendarDialog();
        Bundle args = new Bundle();
        args.putLong("initialDate", initialDate);
        dialog.setArguments(args);
        return dialog;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            mListener = (OnDateSetListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement OnDateSetListener");
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        return new Dialog(requireActivity(), getTheme()){
            @SuppressLint("GestureBackNavigation")
            @Override
            public void onBackPressed() {
                dismiss();
            }
        };
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_custom_calendar, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        selectedDate = Calendar.getInstance();
        if (getArguments() != null) {
            selectedDate.setTimeInMillis(getArguments().getLong("initialDate"));
        }
        currentCalendar = (Calendar) selectedDate.clone();

        tvCurrentMonthYear = view.findViewById(R.id.tvCurrentMonthYear);
        tvSelectedYear = view.findViewById(R.id.tvSelectedYear);
        tvSelectedDate = view.findViewById(R.id.tvSelectedDate);
        rvCalendarGrid = view.findViewById(R.id.rvCalendarGrid);
        ImageButton btnPrevMonth = view.findViewById(R.id.btnPrevMonth);
        ImageButton btnNextMonth = view.findViewById(R.id.btnNextMonth);
        Button btnCancel = view.findViewById(R.id.btnCancel);
        Button btnOk = view.findViewById(R.id.btnOk);

        rvCalendarGrid.setLayoutManager(new GridLayoutManager(getContext(), 7));

        btnPrevMonth.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, -1);
            updateCalendar();
        });

        btnNextMonth.setOnClickListener(v -> {
            currentCalendar.add(Calendar.MONTH, 1);
            updateCalendar();
        });

        btnCancel.setOnClickListener(v -> dismiss());
        btnOk.setOnClickListener(v -> {
            mListener.onDateSet(selectedDate.get(Calendar.YEAR), selectedDate.get(Calendar.MONTH), selectedDate.get(Calendar.DAY_OF_MONTH));
            dismiss();
        });

        updateCalendar();
        updateHeader();
    }

    private void updateCalendar() {
        SimpleDateFormat monthFormat = new SimpleDateFormat("LLLL yyyy 'г.'", new Locale("ru"));
        String monthText = monthFormat.format(currentCalendar.getTime());
        tvCurrentMonthYear.setText(monthText.substring(0, 1).toUpperCase() + monthText.substring(1));

        ArrayList<String> days = new ArrayList<>();
        Calendar tempCalendar = (Calendar) currentCalendar.clone();
        tempCalendar.set(Calendar.DAY_OF_MONTH, 1);

        int firstDayOfMonth = tempCalendar.get(Calendar.DAY_OF_WEEK) - 2;
        if (firstDayOfMonth < 0) firstDayOfMonth = 6;

        for (int i = 0; i < firstDayOfMonth; i++) {
            days.add("");
        }

        int daysInMonth = tempCalendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        for (int i = 1; i <= daysInMonth; i++) {
            days.add(String.valueOf(i));
        }

        int selectedDay = -1;
        if (currentCalendar.get(Calendar.YEAR) == selectedDate.get(Calendar.YEAR) &&
                currentCalendar.get(Calendar.MONTH) == selectedDate.get(Calendar.MONTH)) {
            selectedDay = selectedDate.get(Calendar.DAY_OF_MONTH);
        }

        CalendarAdapter adapter = new CalendarAdapter(days, selectedDay, day -> {
            selectedDate.set(Calendar.YEAR, currentCalendar.get(Calendar.YEAR));
            selectedDate.set(Calendar.MONTH, currentCalendar.get(Calendar.MONTH));
            selectedDate.set(Calendar.DAY_OF_MONTH, Integer.parseInt(day));
            updateHeader();
            updateCalendar();
        });
        rvCalendarGrid.setAdapter(adapter);
    }

    private void updateHeader() {
        SimpleDateFormat yearFormat = new SimpleDateFormat("yyyy", Locale.getDefault());
        tvSelectedYear.setText(yearFormat.format(selectedDate.getTime()));

        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, d MMM", new Locale("ru"));
        String dateText = dateFormat.format(selectedDate.getTime());
        tvSelectedDate.setText(dateText.toUpperCase());
    }
}