package com.flashden.kursachmobilebd;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.ArrayList;
import java.util.List;

public class LocationSelectionBottomSheet extends BottomSheetDialogFragment {

    private LocationSelectionListener mListener;

    public interface LocationSelectionListener {
        void onLocationSelected(String locationName);
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            mListener = (LocationSelectionListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement LocationSelectionListener");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_location, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvLocations = view.findViewById(R.id.rvLocations);
        rvLocations.setLayoutManager(new LinearLayoutManager(getContext()));

        List<String> locations = new ArrayList<>();
        locations.add("Минское море");
        locations.add("Вилейское водохранилище");

        LocationAdapter adapter = new LocationAdapter(locations, locationName -> {
            mListener.onLocationSelected(locationName);
            dismiss();
        });
        rvLocations.setAdapter(adapter);

        view.findViewById(R.id.btnAddNewLocation).setOnClickListener(v -> {
            Intent intent = new Intent(getContext(), AddNewLocationActivity.class);
            startActivity(intent);
            dismiss(); // Закрываем BottomSheet
        });
    }
}