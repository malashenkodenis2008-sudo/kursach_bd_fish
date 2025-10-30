package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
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
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.io.IOException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SmartCameraActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    // View элементы
    private PreviewView previewView;
    private ImageButton flashButton;
    private ImageButton switchCameraButton;
    private View captureButton; // Используем View, чтобы не было проблем с типом
    private LinearLayout photosButton; // <-- Находим кнопку галереи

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

    // =======================================================
    //     ГЛАВНОЕ ИЗМЕНЕНИЕ №1: ЗАПУСК ГАЛЕРЕИ
    // =======================================================
    // Создаем "лончер" для открытия галереи и получения результата
    private final ActivityResultLauncher<String> galleryLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                // Этот код выполнится, когда пользователь выберет картинку
                if (uri != null) {
                    try {
                        // Конвертируем полученный адрес картинки (URI) в Bitmap
                        Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), uri);
                        // Запускаем процесс распознавания и отображения результата
                        processAndShowResult(bitmap);
                    } catch (IOException e) {
                        Toast.makeText(this, "Не удалось загрузить изображение", Toast.LENGTH_SHORT).show();
                        e.printStackTrace();
                    }
                }
            }
    );
    // =======================================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        setContentView(R.layout.activity_smart_camera);
        setupWindowInsets();

        // Инициализация всех View
        previewView = findViewById(R.id.camera_preview);
        flashButton = findViewById(R.id.flash_button);
        switchCameraButton = findViewById(R.id.switch_camera_button);
        captureButton = findViewById(R.id.capture_button);
        photosButton = findViewById(R.id.photos_button); // <-- Находим кнопку по ID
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
        setupPhotosButton(); // <-- Настраиваем кнопку галереи

        // Запрос разрешений и запуск камеры
        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        }
    }

    // =======================================================
    //     ГЛАВНОЕ ИЗМЕНЕНИЕ №2: МЕТОД ДЛЯ КНОПКИ ГАЛЕРЕИ
    // =======================================================
    private void setupPhotosButton() {
        photosButton.setOnClickListener(v -> {
            // Запускаем лончер, который откроет галерею для выбора картинки
            galleryLauncher.launch("image/*");
        });
    }
    // =======================================================

    // =======================================================
    //     ГЛАВНОЕ ИЗМЕНЕНИЕ №3: ОБЩИЙ МЕТОД ДЛЯ ПОКАЗА РЕЗУЛЬТАТА
    // =======================================================
    private void processAndShowResult(Bitmap bitmap) {
        if (bitmap != null) {
            // Запускаем распознавание в фоновом потоке
            executorService.execute(() -> {
                final String result = fishIdentifier.identify(bitmap);
                // Показываем результат пользователю в главном потоке
                runOnUiThread(() -> {
                    capturedImageView.setImageBitmap(bitmap);
                    resultTextView.setText(result);
                    resultOverlay.setVisibility(View.VISIBLE);
                });
            });
        }
    }
    // =======================================================

    private void setupCaptureButton() {
        captureButton.setOnClickListener(v -> {
            Bitmap bitmap = previewView.getBitmap();
            // Теперь просто вызываем наш общий метод
            processAndShowResult(bitmap);
        });
    }

    private void setupCloseResultButton() {
        closeResultButton.setOnClickListener(v -> {
            resultOverlay.setVisibility(View.GONE);
        });
    }

    private void setupAddToCollectionButton() {
        addToCollectionButton.setOnClickListener(v -> {
            Toast.makeText(this, "Функция 'Добавить в коллекцию' в разработке", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }

    // --- Весь остальной код камеры (без изменений) ---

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
            if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                lensFacing = CameraSelector.LENS_FACING_FRONT;
            } else {
                lensFacing = CameraSelector.LENS_FACING_BACK;
            }
            bindPreview();
        });
    }

    private void updateFlashIcon() {
        if (isFlashEnabled) {
            flashButton.setImageResource(R.drawable.ic_flash_on);
        } else {
            flashButton.setImageResource(R.drawable.ic_flash_off);
        }
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.camera_root_layout);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            View topBar = findViewById(R.id.top_bar);
            View bottomBar = findViewById(R.id.bottom_bar);
            topBar.setPadding(topBar.getPaddingLeft(), topInset, topBar.getPaddingRight(), topBar.getPaddingBottom());
            bottomBar.setPadding(bottomBar.getPaddingLeft(), bottomBar.getPaddingTop(), bottomBar.getPaddingRight(), bottomInset);

            ConstraintLayout.LayoutParams params = (ConstraintLayout.LayoutParams) closeResultButton.getLayoutParams();
            params.topMargin = topInset;
            closeResultButton.setLayoutParams(params);

            return insets;
        });
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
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
        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build();
        preview.setSurfaceProvider(previewView.getSurfaceProvider());
        cameraProvider.unbindAll();
        try {
            this.camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview);
            if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                flashButton.setVisibility(View.VISIBLE);
            } else {
                flashButton.setVisibility(View.GONE);
            }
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