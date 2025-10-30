package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.NumberPicker;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

// =======================================================
//     ИЗМЕНЕНИЕ: Добавляем реализацию нового интерфейса
// =======================================================
public class AddCatchActivity extends AppCompatActivity implements LureSelectionBottomSheet.LureSelectionListener, LocationSelectionBottomSheet.LocationSelectionListener {

    private static final String TAG = "AddCatchActivity";

    // --- UI Элементы ---
    private TextView tvSpecies, tvLure, tvLocation; // <-- ДОБАВЛЕНО tvLocation
    private EditText etWeight, etLength;
    private FrameLayout flPhotoContainer;
    private ImageView ivCatchPhoto;
    private LinearLayout llAddPhotoPlaceholder;
    private Uri imageUri;

    // Лаунчер для получения результата (выбранной рыбы)
    private final ActivityResultLauncher<Intent> selectFishLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String selectedFish = result.getData().getStringExtra("selected_fish");
                    tvSpecies.setText(selectedFish);
                }
            }
    );

    // Лаунчеры для фото и разрешений
    private final ActivityResultLauncher<Uri> takePictureLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            isSuccess -> {
                if (isSuccess) {
                    showPhoto(imageUri);
                }
            }
    );
    private final ActivityResultLauncher<String> pickImageLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    imageUri = uri;
                    showPhoto(uri);
                }
            }
    );
    private final ActivityResultLauncher<String[]> requestPermissionLauncher = registerForActivityResult(
            new ActivityResultContracts.RequestMultiplePermissions(),
            permissions -> {
                if (Boolean.TRUE.equals(permissions.get(Manifest.permission.CAMERA))) {
                    takePhoto();
                } else if (isStoragePermissionGranted(permissions)) {
                    pickImageFromGallery();
                } else {
                    Toast.makeText(this, "Разрешение не предоставлено", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_catch);

        // --- Инициализация UI ---
        tvSpecies = findViewById(R.id.tvSpecies);
        tvLure = findViewById(R.id.tvLure);
        tvLocation = findViewById(R.id.tvLocation); // <-- ИНИЦИАЛИЗАЦИЯ tvLocation
        RelativeLayout speciesContainer = findViewById(R.id.speciesContainer);
        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView btnOk = findViewById(R.id.btn_ok);
        etWeight = findViewById(R.id.etWeight);
        etLength = findViewById(R.id.etLength);
        flPhotoContainer = findViewById(R.id.flPhotoContainer);
        ivCatchPhoto = findViewById(R.id.ivCatchPhoto);
        llAddPhotoPlaceholder = findViewById(R.id.llAddPhotoPlaceholder);

        // --- Обработчики кликов ---
        speciesContainer.setOnClickListener(v -> {
            Intent intent = new Intent(AddCatchActivity.this, SelectFishActivity.class);
            selectFishLauncher.launch(intent);
        });

        tvLure.setOnClickListener(v -> {
            LureSelectionBottomSheet lureSheet = new LureSelectionBottomSheet();
            lureSheet.show(getSupportFragmentManager(), "LureBottomSheet");
        });

        // =======================================================
        //     ИЗМЕНЕНИЕ: Добавлен обработчик для "Места"
        // =======================================================
        tvLocation.setOnClickListener(v -> {
            LocationSelectionBottomSheet locationSheet = new LocationSelectionBottomSheet();
            locationSheet.show(getSupportFragmentManager(), "LocationBottomSheet");
        });
        // =======================================================

        btnBack.setOnClickListener(v -> finish());
        btnOk.setOnClickListener(v -> {
            Toast.makeText(AddCatchActivity.this, "Сохранение улова в разработке", Toast.LENGTH_SHORT).show();
            finish();
        });

        etWeight.setOnClickListener(v -> showWeightDialog());
        etLength.setOnClickListener(v -> showLengthDialog());
        flPhotoContainer.setOnClickListener(v -> showPhotoSourceDialog());

        // --- Установка даты и подсказок ---
        TextView tvDate = findViewById(R.id.tvDateValue);
        SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        tvDate.setText(sdf.format(new Date()));
        etWeight.setHint("0.000");
        etLength.setHint("0.00");
    }

    // Метод, который срабатывает после выбора приманки
    @Override
    public void onLureSelected(String lureName) {
        tvLure.setText(lureName);
    }

    // =======================================================
    //     ИЗМЕНЕНИЕ: Добавлен метод, который сработает после выбора места
    // =======================================================
    @Override
    public void onLocationSelected(String locationName) {
        tvLocation.setText(locationName);
    }
    // =======================================================


    // --- Все остальные методы без изменений ---

    private void showPhotoSourceDialog() {
        final CharSequence[] options = {"Сделать фото", "Добавить из фотографий", "Отмена"};
        new AlertDialog.Builder(this)
                .setTitle("Добавить фото")
                .setItems(options, (dialog, item) -> {
                    if (options[item].equals("Сделать фото")) {
                        checkCameraPermissionAndTakePhoto();
                    } else if (options[item].equals("Добавить из фотографий")) {
                        checkStoragePermissionAndPickImage();
                    } else {
                        dialog.dismiss();
                    }
                })
                .show();
    }

    private void checkCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            takePhoto();
        } else {
            requestPermissionLauncher.launch(new String[]{Manifest.permission.CAMERA});
        }
    }

    private void checkStoragePermissionAndPickImage() {
        String permission = getStoragePermission();
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            pickImageFromGallery();
        } else {
            requestPermissionLauncher.launch(new String[]{permission});
        }
    }

    private void takePhoto() {
        try {
            File imageFile = createImageFile();
            imageUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    imageFile
            );
            takePictureLauncher.launch(imageUri);
        } catch (IOException e) {
            Log.e(TAG, "Ошибка создания файла для фото", e);
            Toast.makeText(this, "Не удалось создать файл для фото", Toast.LENGTH_SHORT).show();
        }
    }

    private void pickImageFromGallery() {
        pickImageLauncher.launch("image/*");
    }

    private void showPhoto(Uri uri) {
        Glide.with(this).load(uri).into(ivCatchPhoto);
        ivCatchPhoto.setVisibility(View.VISIBLE);
        llAddPhotoPlaceholder.setVisibility(View.GONE);
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private String getStoragePermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ? Manifest.permission.READ_MEDIA_IMAGES
                : Manifest.permission.READ_EXTERNAL_STORAGE;
    }

    private boolean isStoragePermissionGranted(Map<String, Boolean> permissions) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return Boolean.TRUE.equals(permissions.get(Manifest.permission.READ_MEDIA_IMAGES));
        } else {
            return Boolean.TRUE.equals(permissions.get(Manifest.permission.READ_EXTERNAL_STORAGE));
        }
    }

    private void showWeightDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_weight_picker, null);
        builder.setView(dialogView);
        final AlertDialog dialog = builder.create();
        final NumberPicker npKg = dialogView.findViewById(R.id.npKg);
        final NumberPicker npGrams = dialogView.findViewById(R.id.npGrams);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnOk = dialogView.findViewById(R.id.btnOk);
        npKg.setMinValue(0);
        npKg.setMaxValue(100);
        npKg.setWrapSelectorWheel(false);
        npGrams.setMinValue(0);
        npGrams.setMaxValue(999);
        npGrams.setWrapSelectorWheel(true);
        npGrams.setFormatter(value -> String.format(Locale.getDefault(), "%03d", value));
        try {
            String currentWeight = etWeight.getText().toString();
            if (!currentWeight.isEmpty()) {
                String[] parts = currentWeight.split("\\.");
                npKg.setValue(Integer.parseInt(parts[0]));
                npGrams.setValue(Integer.parseInt(parts[1]));
            }
        } catch (Exception e) {
            // ignore
        }
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnOk.setOnClickListener(v -> {
            int kg = npKg.getValue();
            int grams = npGrams.getValue();
            String result = String.format(Locale.getDefault(), "%d.%03d", kg, grams);
            etWeight.setText(result);
            dialog.dismiss();
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private void showLengthDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LayoutInflater inflater = getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_length_picker, null);
        builder.setView(dialogView);
        final AlertDialog dialog = builder.create();
        final NumberPicker npMeters = dialogView.findViewById(R.id.npMeters);
        final NumberPicker npCm = dialogView.findViewById(R.id.npCm);
        Button btnCancel = dialogView.findViewById(R.id.btnCancel);
        Button btnOk = dialogView.findViewById(R.id.btnOk);
        npMeters.setMinValue(0);
        npMeters.setMaxValue(5);
        npMeters.setWrapSelectorWheel(false);
        npCm.setMinValue(0);
        npCm.setMaxValue(99);
        npCm.setWrapSelectorWheel(true);
        npCm.setFormatter(value -> String.format(Locale.getDefault(), "%02d", value));
        try {
            String currentLength = etLength.getText().toString();
            if (!currentLength.isEmpty()) {
                String[] parts = currentLength.split("\\.");
                npMeters.setValue(Integer.parseInt(parts[0]));
                npCm.setValue(Integer.parseInt(parts[1]));
            }
        } catch (Exception e) {
            // ignore
        }
        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnOk.setOnClickListener(v -> {
            int meters = npMeters.getValue();
            int cm = npCm.getValue();
            String result = String.format(Locale.getDefault(), "%d.%02d", meters, cm);
            etLength.setText(result);
            dialog.dismiss();
        });
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }
}