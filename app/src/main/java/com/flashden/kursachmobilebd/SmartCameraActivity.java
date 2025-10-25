package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;

public class SmartCameraActivity extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;

    private PreviewView previewView;
    private ImageButton flashButton;
    private ImageButton switchCameraButton;

    private ProcessCameraProvider cameraProvider;
    private Camera camera;
    private boolean isFlashEnabled = false;
    private int lensFacing = CameraSelector.LENS_FACING_BACK;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_smart_camera);

        setupWindowInsets();

        previewView = findViewById(R.id.camera_preview);
        flashButton = findViewById(R.id.flash_button);
        switchCameraButton = findViewById(R.id.switch_camera_button);
        ImageButton closeButton = findViewById(R.id.close_button);

        closeButton.setOnClickListener(v -> finish());
        setupFlashButton();
        setupSwitchCameraButton();

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.CAMERA}, CAMERA_PERMISSION_REQUEST_CODE);
        }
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