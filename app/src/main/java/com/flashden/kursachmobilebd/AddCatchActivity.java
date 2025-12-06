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
import android.text.TextUtils;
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
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat; // ИМПОРТ ДОБАВЛЕН

import com.bumptech.glide.Glide;
import com.google.android.material.appbar.AppBarLayout;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.storage.StorageReference;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class AddCatchActivity extends BaseActivity implements
        LureSelectionBottomSheet.LureSelectionListener,
        LocationSelectionBottomSheet.LocationSelectionListener,
        CustomCalendarDialog.OnDateSetListener {

    private static final String TAG = "AddCatchActivity";
    private boolean isDateManuallySelected = false;

    private TextView tvSpecies, tvLure, tvLocation, tvDateValue;
    private EditText etWeight, etLength, etNotes;
    private FrameLayout flPhotoContainer;
    private ImageView ivCatchPhoto;
    private LinearLayout llAddPhotoPlaceholder;
    private Uri imageUri;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    private String speciesFromCamera = null;

    private Calendar selectedDateTime = Calendar.getInstance();

    private final ActivityResultLauncher<Intent> selectFishLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String selectedFish = result.getData().getStringExtra("selected_fish");
                    tvSpecies.setText(selectedFish);
                }
            }
    );
    private final ActivityResultLauncher<Uri> takePictureLauncher = registerForActivityResult(
            new ActivityResultContracts.TakePicture(),
            isSuccess -> {
                if (isSuccess) showPhoto(imageUri);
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

        // Окно для отрсовки статусбара
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        // иконки переделываем в темные
        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (windowInsetsController != null) {
            windowInsetsController.setAppearanceLightStatusBars(true); // true = темные иконки
        }

        setContentView(R.layout.activity_add_catch);

        View root = findViewById(R.id.add_catch_root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

            // AppBar получает отступ сверху, чтобы не наезжать на статус-бар
            AppBarLayout appBar = findViewById(R.id.appBarLayout);
            appBar.setPadding(0, topInset, 0, 0);

            View scrollContent = findViewById(R.id.scroll_content_layout);
            scrollContent.setPadding(scrollContent.getPaddingLeft(), scrollContent.getPaddingTop(), scrollContent.getPaddingRight(), bottomInset);
            return insets;
        });

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        tvSpecies = findViewById(R.id.tvSpecies);
        tvLure = findViewById(R.id.tvLure);
        tvLocation = findViewById(R.id.tvLocation);
        tvDateValue = findViewById(R.id.tvDateValue);
        etNotes = findViewById(R.id.etNotes);
        RelativeLayout speciesContainer = findViewById(R.id.speciesContainer);
        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView btnOk = findViewById(R.id.btn_ok);
        etWeight = findViewById(R.id.etWeight);
        etLength = findViewById(R.id.etLength);
        flPhotoContainer = findViewById(R.id.flPhotoContainer);
        ivCatchPhoto = findViewById(R.id.ivCatchPhoto);
        llAddPhotoPlaceholder = findViewById(R.id.llAddPhotoPlaceholder);

        speciesContainer.setOnClickListener(v -> {
            if (speciesFromCamera == null) {
                Intent intent = new Intent(AddCatchActivity.this, SelectFishActivity.class);
                selectFishLauncher.launch(intent);
            } else {
                Toast.makeText(this, "Вид определен камерой", Toast.LENGTH_SHORT).show();
            }
        });

        tvLure.setOnClickListener(v -> {
            LureSelectionBottomSheet lureSheet = new LureSelectionBottomSheet();
            lureSheet.show(getSupportFragmentManager(), "LureBottomSheet");
        });
        tvLocation.setOnClickListener(v -> {
            LocationSelectionBottomSheet locationSheet = new LocationSelectionBottomSheet();
            locationSheet.show(getSupportFragmentManager(), "LocationBottomSheet");
        });
        tvDateValue.setOnClickListener(v -> showDatePickerDialog());
        btnBack.setOnClickListener(v -> finish());
        btnOk.setOnClickListener(v -> saveCatch());
        etWeight.setOnClickListener(v -> showWeightDialog());
        etLength.setOnClickListener(v -> showLengthDialog());
        flPhotoContainer.setOnClickListener(v -> showPhotoSourceDialog());

        handleIncomingIntent();
        updateDateTextView();
        etWeight.setHint("0.000");
        etLength.setHint("0.00");
    }

    private void handleIncomingIntent() {
        Intent intent = getIntent();
        if (intent != null) {
            speciesFromCamera = intent.getStringExtra("species_from_camera");
            String imageUriString = intent.getStringExtra("image_uri_from_camera");

            if (speciesFromCamera != null) tvSpecies.setText(speciesFromCamera);
            if (imageUriString != null) {
                imageUri = Uri.parse(imageUriString);
                showPhoto(imageUri);
            }
        }
    }

    private void saveCatch() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Для сохранения войдите в аккаунт", Toast.LENGTH_SHORT).show();
            return;
        }

        String species = tvSpecies.getText().toString();
        String location = tvLocation.getText().toString();
        String weightStr = etWeight.getText().toString();
        String lengthStr = etLength.getText().toString();
        double weight = 0.0;
        double length = 0.0;

        try { weight = Double.parseDouble(weightStr); } catch (Exception ignored) {}
        try { length = Double.parseDouble(lengthStr); } catch (Exception ignored) {}

        if (weight <= 0 || length <= 0) {
            Toast.makeText(this, "Вес и длина должны быть положительными.", Toast.LENGTH_SHORT).show();
            return;
        }
        Calendar currentDateTime = Calendar.getInstance();
        if (selectedDateTime.after(currentDateTime)) {
            Toast.makeText(this, "Дата поимки не может быть в будущем.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (imageUri == null) {
            Toast.makeText(this, "Добавьте фото улова", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(species) || species.contains("выбрать")) {
            Toast.makeText(this, "Выберите вид рыбы", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(location) || location.contains("выбрать")) {
            Toast.makeText(this, "Выберите место", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Сохранение...", Toast.LENGTH_SHORT).show();

        String localImagePath = saveImageToLocalStorage(imageUri);
        if (localImagePath == null) {
            Toast.makeText(this, "Ошибка сохранения фото на телефоне", Toast.LENGTH_SHORT).show();
            return;
        }

        saveAllDataToFirestore(localImagePath, weight, length);
    }

    private String saveImageToLocalStorage(Uri sourceUri) {
        try {
            File directory = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (directory != null && !directory.exists()) {
                directory.mkdirs();
            }

            String fileName = "catch_" + System.currentTimeMillis() + ".jpg";
            File destFile = new File(directory, fileName);

            InputStream inputStream = getContentResolver().openInputStream(sourceUri);
            OutputStream outputStream = new FileOutputStream(destFile);

            byte[] buffer = new byte[1024];
            int length;
            while ((length = inputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, length);
            }

            outputStream.close();
            inputStream.close();

            return Uri.fromFile(destFile).toString();
        } catch (Exception e) {
            Log.e(TAG, "Ошибка сохранения локального фото", e);
            return null;
        }
    }

    private void saveAllDataToFirestore(String localImageUrl, double weight, double length) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) return;
        final String userId = currentUser.getUid();

        db.runTransaction((Transaction.Function<Void>) transaction -> {
            DocumentReference catchCounterRef = db.collection("Auto_increment_schetchik_add_inf").document("collection_record_counter");
            DocumentSnapshot catchCounterSnap = transaction.get(catchCounterRef);
            Long lastCatchId = catchCounterSnap.getLong("last_id");
            if (lastCatchId == null) lastCatchId = 0L;
            long newCatchId = lastCatchId + 1;

            Map<String, Object> catchData = new HashMap<>();
            catchData.put("ID_record", newCatchId);
            catchData.put("Document_ID", userId);
            catchData.put("Type_of_fish", tvSpecies.getText().toString());
            catchData.put("Date_of_capture", new Timestamp(selectedDateTime.getTime()));
            catchData.put("Weight", weight);
            catchData.put("Long", length);
            catchData.put("Place", tvLocation.getText().toString().replace("Нажми, чтобы выбрать", ""));
            catchData.put("Bait", tvLure.getText().toString().replace("Нажми, чтобы выбрать", ""));
            catchData.put("Notes", etNotes.getText().toString());
            catchData.put("image_url", localImageUrl);

            if (speciesFromCamera != null) {
                DocumentReference recognitionCounterRef = db.collection("Auto_increment_schetchik_add_inf").document("smart_camera_counter");
                DocumentSnapshot recognitionCounterSnap = transaction.get(recognitionCounterRef);
                Long lastRecognitionId = recognitionCounterSnap.getLong("last_id");
                if (lastRecognitionId == null) lastRecognitionId = 100L;
                long newRecognitionId = lastRecognitionId + 1;

                catchData.put("ID_recognition", newRecognitionId);

                Map<String, Object> recognitionData = new HashMap<>();
                recognitionData.put("ID_recognition", newRecognitionId);
                recognitionData.put("Document_ID", userId);
                recognitionData.put("Certain_type", speciesFromCamera);
                recognitionData.put("image_url", localImageUrl);

                DocumentReference newRecognitionDocRef = db.collection("smart_camera").document();
                transaction.set(newRecognitionDocRef, recognitionData);
                transaction.update(recognitionCounterRef, "last_id", newRecognitionId);
            }

            DocumentReference newCatchDocRef = db.collection("collection_of_caught_fish").document();
            transaction.set(newCatchDocRef, catchData);
            transaction.update(catchCounterRef, "last_id", newCatchId);

            return null;
        }).addOnSuccessListener(aVoid -> {
            Toast.makeText(AddCatchActivity.this, "Улов успешно сохранен!", Toast.LENGTH_SHORT).show();
            navigateToCollection();
        }).addOnFailureListener(e -> {
            Log.w(TAG, "Ошибка транзакции сохранения улова", e);
            Toast.makeText(this, "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    private void navigateToCollection() {
        Intent intent = new Intent(AddCatchActivity.this, CollectionActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private void showDatePickerDialog() {
        CustomCalendarDialog calendarDialog = CustomCalendarDialog.newInstance(selectedDateTime.getTimeInMillis());
        calendarDialog.show(getSupportFragmentManager(), "CustomCalendarDialog");
    }

    @Override
    public void onDateSet(int year, int month, int day) {
        selectedDateTime.set(Calendar.YEAR, year);
        selectedDateTime.set(Calendar.MONTH, month);
        selectedDateTime.set(Calendar.DAY_OF_MONTH, day);
        isDateManuallySelected = true;
        updateDateTextView();
    }

    private void updateDateTextView() {
        SimpleDateFormat sdf;
        if (isDateManuallySelected) {
            sdf = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
        } else {
            sdf = new SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault());
        }
        tvDateValue.setText(sdf.format(selectedDateTime.getTime()));
    }

    @Override public void onLureSelected(String lureName) { tvLure.setText(lureName); }
    @Override public void onLocationSelected(String locationName) { tvLocation.setText(locationName); }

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
            imageUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", imageFile);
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
        } catch (Exception e) {}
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
        } catch (Exception e) {}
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