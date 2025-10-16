package com.flashden.kursachmobilebd;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

public class FishSelectionBottomSheet extends BottomSheetDialogFragment {

    private FishAdapter.OnFishSelectedListener listener;

    public static FishSelectionBottomSheet newInstance() {
        return new FishSelectionBottomSheet();
    }

    public void setOnFishSelectedListener(FishAdapter.OnFishSelectedListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_fish_selection, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        RecyclerView rvFish = view.findViewById(R.id.rvFish);
        rvFish.setLayoutManager(new LinearLayoutManager(getContext()));
        FishAdapter adapter = new FishAdapter(FishingBiteCalculator.getAllFish(), fish -> {
            if (listener != null) {
                listener.onFishSelected(fish);
            }
            dismiss();
        });
        rvFish.setAdapter(adapter);
    }
}