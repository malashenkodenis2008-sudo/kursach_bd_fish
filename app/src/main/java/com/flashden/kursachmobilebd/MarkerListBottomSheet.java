package com.flashden.kursachmobilebd;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.io.Serializable;
import java.util.ArrayList;

public class MarkerListBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_MARKERS = "arg_markers";
    private static final String ARG_LOCATION = "arg_location";

    private ArrayList<CustomMarkerData> markerList;
    private Location currentLocation;
    private OnMarkerAction listener;

    public interface OnMarkerAction {
        void onFindMarker(CustomMarkerData markerData);
    }

    public static MarkerListBottomSheet newInstance(ArrayList<CustomMarkerData> markers, Location location) {
        MarkerListBottomSheet fragment = new MarkerListBottomSheet();
        Bundle args = new Bundle();
        args.putSerializable(ARG_MARKERS, markers);
        args.putParcelable(ARG_LOCATION, location);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnMarkerAction) {
            listener = (OnMarkerAction) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement OnMarkerAction");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            markerList = (ArrayList<CustomMarkerData>) getArguments().getSerializable(ARG_MARKERS);
            currentLocation = getArguments().getParcelable(ARG_LOCATION);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_marker_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        RecyclerView rvMarkers = view.findViewById(R.id.rv_marker_list);
        rvMarkers.setLayoutManager(new LinearLayoutManager(getContext()));

        MarkerListAdapter adapter = new MarkerListAdapter(markerList, currentLocation, markerData -> {
            if (listener != null) {
                listener.onFindMarker(markerData);
            }
            dismiss();
        });
        rvMarkers.setAdapter(adapter);
    }

    @Override
    public void onStart() {
        super.onStart();

        Dialog dialog = getDialog();
        if (dialog != null) {
            Window window = dialog.getWindow();
            View bottomSheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);

            if (window != null && bottomSheet != null) {
                // 1. Позволяем нашему макету рисовать "под" системными панелями
                WindowCompat.setDecorFitsSystemWindows(window, false);

                // 2. Устанавливаем цвет системных панелей в цвет фона нашего BottomSheet
                int backgroundColor = Color.parseColor("#212A3E");
                window.setStatusBarColor(backgroundColor);
                window.setNavigationBarColor(backgroundColor);

                // 3. Указываем системе, что фон темный, чтобы иконки (часы, батарея) стали светлыми
                WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(window, bottomSheet);
                if (insetsController != null) {
                    insetsController.setAppearanceLightStatusBars(false); // Иконки в статус-баре -> светлые
                    insetsController.setAppearanceLightNavigationBars(false); // Кнопки в навигации -> светлые
                }

                // 4. Настраиваем поведение BottomSheet, чтобы он сразу открывался на весь экран
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);

                // 5. Устанавливаем отступы для самого контента, чтобы он не заезжал под системные иконки
                ViewCompat.setOnApplyWindowInsetsListener(bottomSheet, (v, insets) -> {
                    int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                    int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                    v.setPadding(0, topInset, 0, bottomInset);
                    return insets;
                });
            }
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        listener = null;
    }
}