package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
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

// Логика экрана "Новая приманка"
public class AddNewLureActivity extends AppCompatActivity {

    private static final String TAG = "AddNewLureActivity";

    private FrameLayout flPhotoContainer;
    private ImageView ivLurePhoto;
    private LinearLayout llAddPhotoPlaceholder;
    private Uri imageUri;

    // --- Лаунчеры для фото и разрешений (скопированы из AddCatchActivity) ---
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
        setContentView(R.layout.activity_add_new_lure);

        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView btnOk = findViewById(R.id.btn_ok);
        flPhotoContainer = findViewById(R.id.flPhotoContainer);
        ivLurePhoto = findViewById(R.id.ivLurePhoto);
        llAddPhotoPlaceholder = findViewById(R.id.llAddPhotoPlaceholder);

        btnBack.setOnClickListener(v -> finish());
        btnOk.setOnClickListener(v -> {
            Toast.makeText(this, "Сохранение приманки в разработке", Toast.LENGTH_SHORT).show();
            finish();
        });

        flPhotoContainer.setOnClickListener(v -> showPhotoSourceDialog());
    }

    // --- Все методы для работы с фото, скопированные из AddCatchActivity ---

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
        Glide.with(this).load(uri).into(ivLurePhoto);
        ivLurePhoto.setVisibility(View.VISIBLE);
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
}