package com.flashden.kursachmobilebd;

import android.content.Context;
import android.content.Intent; // <-- ДОБАВЛЕН ИМПОРТ
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import java.util.ArrayList;
import java.util.List;

public class LureSelectionBottomSheet extends BottomSheetDialogFragment {

    private LureSelectionListener mListener;

    public interface LureSelectionListener {
        void onLureSelected(String lureName);
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        try {
            mListener = (LureSelectionListener) context;
        } catch (ClassCastException e) {
            throw new ClassCastException(context.toString() + " must implement LureSelectionListener");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_lure, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvLures = view.findViewById(R.id.rvLures);
        rvLures.setLayoutManager(new LinearLayoutManager(getContext()));

        List<Lure> lures = new ArrayList<>();
        lures.add(new Lure("Серебристая блесна", R.drawable.ic_lure_placeholder_1));
        lures.add(new Lure("Оранжевый твистер", R.drawable.ic_lure_placeholder_2));
        lures.add(new Lure("Желтая приманка", R.drawable.ic_lure_placeholder_3));

        LureAdapter adapter = new LureAdapter(lures, lure -> {
            mListener.onLureSelected(lure.getName());
            dismiss();
        });
        rvLures.setAdapter(adapter);

        // =======================================================
        //     ИЗМЕНЕНИЕ ЗДЕСЬ: Запускаем новую активность
        // =======================================================
        view.findViewById(R.id.btnAddNewLure).setOnClickListener(v -> {
            // Создаем Intent для запуска AddNewLureActivity
            Intent intent = new Intent(getContext(), AddNewLureActivity.class);
            startActivity(intent);
            dismiss(); // Закрываем BottomSheet
        });
        // =======================================================
    }
}