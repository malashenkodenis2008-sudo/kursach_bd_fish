package com.flashden.kursachmobilebd;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputLayout;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AddMarkerBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_LAT_LNG = "arg_lat_lng";
    private static final String ARG_EDIT_MARKER_DATA = "arg_edit_marker_data";

    private LatLng initialPosition;
    private OnMarkerSaveListener mListener;
    private MarkerIconAdapter adapter;
    private List<MarkerIcon> iconList;

    private EditText etMarkerName;
    private EditText etMarkerComment;
    private EditText etLatitude;
    private EditText etLongitude;
    private LinearLayout manualCoordsContainer;
    private TextView tvManualCoordsToggle;
    private TextInputLayout layoutMarkerName;
    private TextInputLayout layoutMarkerComment;
    private Button btnAddMarker;
    private TextView tvTitle; // <-- НОВОЕ: Ссылка на заголовок

    private CustomMarkerData existingMarkerData;

    public interface OnMarkerSaveListener {
        void onMarkerSave(CustomMarkerData markerData);
    }

    public static AddMarkerBottomSheet newInstance(LatLng latLng) {
        AddMarkerBottomSheet fragment = new AddMarkerBottomSheet();
        Bundle args = new Bundle();
        args.putParcelable(ARG_LAT_LNG, latLng);
        fragment.setArguments(args);
        return fragment;
    }

    public static AddMarkerBottomSheet newInstanceForEdit(CustomMarkerData markerData) {
        AddMarkerBottomSheet fragment = new AddMarkerBottomSheet();
        Bundle args = new Bundle();
        args.putSerializable(ARG_EDIT_MARKER_DATA, markerData);
        fragment.setArguments(args);
        return fragment;
    }


    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof OnMarkerSaveListener) {
            mListener = (OnMarkerSaveListener) context;
        } else {
            throw new RuntimeException(context.toString() + " must implement OnMarkerSaveListener");
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            if (getArguments().containsKey(ARG_EDIT_MARKER_DATA)) {
                existingMarkerData = (CustomMarkerData) getArguments().getSerializable(ARG_EDIT_MARKER_DATA);
                if (existingMarkerData != null) {
                    initialPosition = existingMarkerData.getPosition();
                }
            } else {
                initialPosition = getArguments().getParcelable(ARG_LAT_LNG);
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.bottom_sheet_add_marker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etMarkerName = view.findViewById(R.id.et_marker_name);
        etMarkerComment = view.findViewById(R.id.et_marker_comment);
        layoutMarkerName = view.findViewWithTag("layout_marker_name");
        layoutMarkerComment = view.findViewWithTag("layout_marker_comment");
        RecyclerView rvIcons = view.findViewById(R.id.rv_marker_icons);
        Button btnClear = view.findViewById(R.id.btn_clear);
        btnAddMarker = view.findViewById(R.id.btn_add_marker);
        tvManualCoordsToggle = view.findViewById(R.id.tv_manual_coords_toggle);
        manualCoordsContainer = view.findViewById(R.id.manual_coords_container);
        etLatitude = view.findViewById(R.id.et_latitude);
        etLongitude = view.findViewById(R.id.et_longitude);
        tvTitle = view.findViewById(R.id.tv_bottom_sheet_title); // <-- НОВОЕ: Инициализация заголовка

        setupIconList();

        adapter = new MarkerIconAdapter(iconList, position -> {
            MarkerIcon selectedIcon = iconList.get(position);
            boolean isPointsIcon = selectedIcon.getName().equals("Точки");
            updateFieldsState(isPointsIcon);
        });
        rvIcons.setAdapter(adapter);

        tvManualCoordsToggle.setOnClickListener(v -> {
            manualCoordsContainer.setVisibility(
                    manualCoordsContainer.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE
            );
        });

        btnClear.setOnClickListener(v -> clearFields());
        btnAddMarker.setOnClickListener(v -> saveMarker());

        if (existingMarkerData != null) {
            populateFieldsForEdit();
        }
    }

    private void updateFieldsState(boolean isPointsIcon) {
        etMarkerName.setEnabled(!isPointsIcon);
        etMarkerComment.setEnabled(!isPointsIcon);
        if (isPointsIcon) {
            etMarkerName.setText("");
            etMarkerComment.setText("");
            if (layoutMarkerName != null) layoutMarkerName.setHint("Автоматическое название"); else etMarkerName.setHint("Автоматическое название");
            if (layoutMarkerComment != null) layoutMarkerComment.setHint(""); else etMarkerComment.setHint("");
        } else {
            if (layoutMarkerName != null) layoutMarkerName.setHint("Название"); else etMarkerName.setHint("Название");
            if (layoutMarkerComment != null) layoutMarkerComment.setHint("Комментарий"); else etMarkerComment.setHint("Комментарий");
        }
    }

    private void populateFieldsForEdit() {
        // ИЗМЕНЕНИЕ: Меняем заголовок и текст кнопки
        tvTitle.setText("Редактирование метки");
        btnAddMarker.setText("Сохранить");

        etMarkerName.setText(existingMarkerData.getTitle());
        etMarkerComment.setText(existingMarkerData.getSnippet());

        // Находим и выбираем нужную иконку
        for (int i = 0; i < iconList.size(); i++) {
            if (iconList.get(i).getName().equals(existingMarkerData.getIconType())) {
                adapter.setSelectedPosition(i);
                break;
            }
        }

        // Блокируем поля, если тип "Точки"
        if ("Точки".equals(existingMarkerData.getIconType())) {
            updateFieldsState(true);
            etMarkerName.setText(""); // Очищаем, так как для точек название не редактируется
        }
    }


    private void saveMarker() {
        String name = etMarkerName.getText().toString().trim();
        String comment = etMarkerComment.getText().toString().trim();
        int selectedPosition = adapter.getSelectedPosition();
        LatLng finalPosition = initialPosition;

        if (selectedPosition == RecyclerView.NO_POSITION) {
            Toast.makeText(getContext(), "Выберите иконку для метки", Toast.LENGTH_SHORT).show();
            return;
        }

        if (manualCoordsContainer.getVisibility() == View.VISIBLE) {
            String latStr = etLatitude.getText().toString().trim();
            String lonStr = etLongitude.getText().toString().trim();
            if (!TextUtils.isEmpty(latStr) && !TextUtils.isEmpty(lonStr)) {
                try {
                    finalPosition = new LatLng(Double.parseDouble(latStr), Double.parseDouble(lonStr));
                } catch (NumberFormatException e) {
                    Toast.makeText(getContext(), "Неверный формат координат", Toast.LENGTH_SHORT).show();
                    return;
                }
            } else if (existingMarkerData == null) { // Требуем координаты только при создании
                Toast.makeText(getContext(), "Введите широту и долготу", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        MarkerIcon selectedIcon = iconList.get(selectedPosition);
        String selectedIconType = selectedIcon.getName();

        if (selectedIconType.equals("Точки")) {
            name = (existingMarkerData != null) ? existingMarkerData.getTitle() : "";
            comment = "";
        } else {
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(getContext(), "Введите название метки", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        int selectedIconResId = selectedIcon.getIconResId();

        String docId = (existingMarkerData != null) ? existingMarkerData.getDocumentId() : null;
        Date creationDate = (existingMarkerData != null) ? existingMarkerData.getCreationDate() : null;

        CustomMarkerData markerData = new CustomMarkerData(finalPosition, name, comment, selectedIconResId, selectedIconType, docId, creationDate);
        mListener.onMarkerSave(markerData);
        dismiss();
    }

    private void clearFields() {
        etMarkerName.setText("");
        etMarkerComment.setText("");
        etLatitude.setText("");
        etLongitude.setText("");
        adapter.clearSelection();
        updateFieldsState(false);
    }

    private void setupIconList() {
        iconList = new ArrayList<>();
        iconList.add(new MarkerIcon("Рыба", R.drawable.ic_marker_fish));
        iconList.add(new MarkerIcon("Поплавок", R.drawable.ic_marker_float));
        iconList.add(new MarkerIcon("Крючок", R.drawable.ic_marker_hook));
        iconList.add(new MarkerIcon("Лунка", R.drawable.ic_marker_ice_hole));
        iconList.add(new MarkerIcon("Трава", R.drawable.ic_marker_grass));
        iconList.add(new MarkerIcon("Камни", R.drawable.ic_marker_stones));
        iconList.add(new MarkerIcon("Внимание", R.drawable.ic_marker_warning));
        iconList.add(new MarkerIcon("Фарватер", R.drawable.ic_marker_fairway));
        iconList.add(new MarkerIcon("Причал", R.drawable.ic_marker_pier));
        iconList.add(new MarkerIcon("Лагерь", R.drawable.ic_marker_camp));
        iconList.add(new MarkerIcon("Грибы", R.drawable.ic_marker_mushrooms));
        iconList.add(new MarkerIcon("Точки", R.drawable.ic_marker_points));
    }

    @Override
    public void onDetach() {
        super.onDetach();
        mListener = null;
    }
}