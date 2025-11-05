package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
// <-- ДОБАВЛЯЕМ НУЖНЫЕ ИМПОРТЫ
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
// <-- КОНЕЦ ИМПОРТОВ
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SmartCameraActivity extends AppCompatActivity {

    private static final String TAG = "SmartCameraActivity";
    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    // View элементы
    private PreviewView previewView;
    private ImageButton flashButton;
    private ImageButton switchCameraButton;
    private View captureButton;
    private LinearLayout photosButton;

    // Элементы экрана результата
    private ConstraintLayout resultOverlay;
    private ImageView capturedImageView;
    private TextView resultTextView;
    private ImageButton closeResultButton;
    private Button addToCollectionButton;

    // Логика камеры
    private ProcessCameraProvider cameraProvider;
    private Camera camera;
    private boolean isFlashEnabled = false;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;

    // Логика распознавания
    private FishIdentifier fishIdentifier;
    private ExecutorService executorService;
    private Bitmap lastCapturedBitmap;

    // Лаунчер для галереи
    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    try {
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), uri);
                        processAndShowResult(bitmap);
                    } catch (IOException e) {
                        Toast.makeText(this, "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show();
                        e.printStackTrace();
                    }
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        setContentView(R.layout.activity_smart_camera);
        setupWindowInsets();

        // Инициализация View
        previewView = findViewById(R.id.camera_preview);
        flashButton = findViewById(R.id.flash_button);
        switchCameraButton = findViewById(R.id.switch_camera_button);
        captureButton = findViewById(R.id.capture_button);
        photosButton = findViewById(R.id.photos_button);
        ImageButton closeButton = findViewById(R.id.close_button);
        resultOverlay = findViewById(R.id.result_overlay);
        capturedImageView = findViewById(R.id.captured_image_view);
        resultTextView = findViewById(R.id.result_text_view);
        closeResultButton = findViewById(R.id.close_result_button);
        addToCollectionButton = findViewById(R.id.add_to_collection_button);

        // Инициализация логики
        fishIdentifier = new FishIdentifier(this);
        executorService = Executors.newSingleThreadExecutor();

        // Настройка кнопок
        closeButton.setOnClickListener(v -> finish());
        setupFlashButton();
        setupSwitchCameraButton();
        setupCaptureButton();
        setupCloseResultButton();
        setupAddToCollectionButton();
        setupPhotosButton();

        // Запрос разрешений и запуск камеры
        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        }
    }


    private void setupAddToCollectionButton() {
        addToCollectionButton.setOnClickListener(v -> {
            String fishType = resultTextView.getText().toString();

            if (lastCapturedBitmap != null && !fishType.isEmpty() && !fishType.contains("Не удалось")) {
                Uri imageUri = saveBitmapToCache(lastCapturedBitmap);

                if (imageUri != null) {
                    Intent intent = new Intent(SmartCameraActivity.this, AddCatchActivity.class);
                    intent.putExtra("image_uri_from_camera", imageUri.toString());
                    intent.putExtra("species_from_camera", fishType);
                    startActivity(intent);
                    resultOverlay.setVisibility(View.GONE);
                } else {
                    Toast.makeText(this, "Не удалось передать фото", Toast.LENGTH_SHORT).show();
                }

            } else {
                Toast.makeText(this, "Нельзя добавить неопределенный вид", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // =======================================================
    //     ГЛАВНОЕ ИЗМЕНЕНИЕ: Создаем уникальное имя файла
    // =======================================================
    private Uri saveBitmapToCache(Bitmap bitmap) {
        try {
            File cachePath = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "temp_images");
            cachePath.mkdirs();

            // Создаем уникальное имя файла на основе текущего времени
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmssSSS", Locale.getDefault()).format(new Date());
            String fileName = "recognized_fish_" + timeStamp + ".jpg";
            File imageFile = new File(cachePath, fileName);

            FileOutputStream stream = new FileOutputStream(imageFile);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, stream);
            stream.close();

            return FileProvider.getUriForFile(
                    SmartCameraActivity.this,
                    getPackageName() + ".fileprovider",
                    imageFile
            );
        } catch (IOException e) {
            Log.e(TAG, "Ошибка сохранения временного файла", e);
            return null;
        }
    }
    // =======================================================

    private void setupPhotosButton() {
        photosButton.setOnClickListener(v -> galleryLauncher.launch("image/*"));
    }
    private void processAndShowResult(Bitmap bitmap) {
        if (bitmap != null) {
            lastCapturedBitmap = bitmap;
            executorService.execute(() -> {
                final String result = fishIdentifier.identify(bitmap);
                runOnUiThread(() -> {
                    capturedImageView.setImageBitmap(bitmap);
                    resultTextView.setText(result);
                    resultOverlay.setVisibility(View.VISIBLE);
                });
            });
        }
    }
    private void setupCaptureButton() {
        captureButton.setOnClickListener(v -> {
            Bitmap bitmap = previewView.getBitmap();
            processAndShowResult(bitmap);
        });
    }
    private void setupCloseResultButton() {
        closeResultButton.setOnClickListener(v -> resultOverlay.setVisibility(View.GONE));
    }
    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
    private void setupFlashButton() {
        flashButton.setOnClickListener(v -> {
            if (camera != null && camera.getCameraInfo().hasFlashUnit()) {
                isFlashEnabled = !isFlashEnabled;
                camera.getCameraControl().enableTorch(isFlashEnabled);
                updateFlashIcon();
            } else {
                Toast.makeText(this, "Вспышка недоступна", Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void setupSwitchCameraButton() {
        switchCameraButton.setOnClickListener(v -> {
            lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK) ? CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;
            bindPreview();
        });
    }
    private void updateFlashIcon() {
        flashButton.setImageResource(isFlashEnabled ? R.drawable.ic_flash_on : R.drawable.ic_flash_off);
    }
    private void setupWindowInsets() {
        View root = findViewById(R.id.camera_root_layout);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            findViewById(R.id.top_bar).setPadding(0, topInset, 0, 0);
            findViewById(R.id.bottom_bar).setPadding(0, 0, 0, bottomInset);
            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) closeResultButton.getLayoutParams();
            params.topMargin = topInset;
            closeResultButton.setLayoutParams(params);
            return insets;
        });
    }
    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }
    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                this.cameraProvider = cameraProviderFuture.get();
                bindPreview();
            } catch (ExecutionException | InterruptedException e) {
                Toast.makeText(this, "Ошибка запуска камеры: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }, ContextCompat.getMainExecutor(this));
    }
    void bindPreview() {
        if (cameraProvider == null) return;
        Preview preview = new Preview.Builder().build();
        CameraSelector cameraSelector = new CameraSelector.Builder().requireLensFacing(lensFacing).build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        cameraProvider.unbindAll();
        try {
            this.camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview);
            flashButton.setVisibility(lensFacing == CameraSelector.LENS_FACING_BACK ? View.VISIBLE : View.GONE);
            isFlashEnabled = false;
            updateFlashIcon();
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось переключить камеру.", Toast.LENGTH_SHORT).show();
            if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                lensFacing = CameraSelector.LENS_FACING_BACK;
                bindPreview();
            }
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Для работы этой функции необходимо разрешение на использование камеры.", Toast.LENGTH_LONG).show();
                finish();
            }
        }
    }
}