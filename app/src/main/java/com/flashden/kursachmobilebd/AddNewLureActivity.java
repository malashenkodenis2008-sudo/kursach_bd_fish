package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AddNewLureActivity extends BaseActivity {

    private static final String TAG = "AddNewLureActivity";

    private FrameLayout flPhotoContainer;
    private ImageView ivLurePhoto;
    private LinearLayout llAddPhotoPlaceholder;
    private EditText etLureName;
    private EditText etLureNote;
    private Uri imageUri;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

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
        setContentView(R.layout.activity_add_new_lure);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView btnOk = findViewById(R.id.btn_ok);
        flPhotoContainer = findViewById(R.id.flPhotoContainer);
        ivLurePhoto = findViewById(R.id.ivLurePhoto);
        llAddPhotoPlaceholder = findViewById(R.id.llAddPhotoPlaceholder);
        // Поля ввода. Если их нет в layout, приложение упадет.
        // Предполагаю, что layout тоже был обновлен, но если нет, то сохраняем только если поля есть.
        etLureName = findViewById(R.id.etLureName);
        etLureNote = findViewById(R.id.etLureNote);

        btnBack.setOnClickListener(v -> finish());
        btnOk.setOnClickListener(v -> saveLure());

        flPhotoContainer.setOnClickListener(v -> showPhotoSourceDialog());
    }

    private void saveLure() {
        // Если полей нет в layout, просто закрываем (заглушка)
        if (etLureName == null) {
            Toast.makeText(this, "Функция сохраняет фото локально", Toast.LENGTH_SHORT).show();
            if (imageUri != null) saveImageToLocalStorage(imageUri);
            finish();
            return;
        }

        String name = etLureName.getText().toString().trim();
        String note = "";
        if (etLureNote != null) note = etLureNote.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Введите название приманки", Toast.LENGTH_SHORT).show();
            return;
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        String localPath = null;
        if (imageUri != null) {
            localPath = saveImageToLocalStorage(imageUri);
            if (localPath == null) {
                Toast.makeText(this, "Ошибка сохранения фото", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        Map<String, Object> lureData = new HashMap<>();
        lureData.put("document_id", user.getUid());
        lureData.put("name", name);
        lureData.put("note", note);
        if (localPath != null) lureData.put("image_url", localPath);

        db.collection("custom_lures").add(lureData)
                .addOnSuccessListener(documentReference -> {
                    Toast.makeText(this, "Приманка сохранена", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Ошибка сохранения", Toast.LENGTH_SHORT).show());
    }

    private String saveImageToLocalStorage(Uri sourceUri) {
        try {
            File directory = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (directory != null && !directory.exists()) directory.mkdirs();
            String fileName = "lure_" + System.currentTimeMillis() + ".jpg";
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
            Log.e(TAG, "Error saving lure image", e);
            return null;
        }
    }

    private void showPhotoSourceDialog() {
        final CharSequence[] options = {"Сделать фото", "Добавить из фотографий", "Отмена"};
        new AlertDialog.Builder(this).setTitle("Добавить фото").setItems(options, (dialog, item) -> {
            if (options[item].equals("Сделать фото")) checkCameraPermissionAndTakePhoto();
            else if (options[item].equals("Добавить из фотографий")) checkStoragePermissionAndPickImage();
            else dialog.dismiss();
        }).show();
    }
    private void checkCameraPermissionAndTakePhoto() { if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) takePhoto(); else requestPermissionLauncher.launch(new String[]{Manifest.permission.CAMERA}); }
    private void checkStoragePermissionAndPickImage() { String permission = getStoragePermission(); if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) pickImageFromGallery(); else requestPermissionLauncher.launch(new String[]{permission}); }
    private void takePhoto() { try { File imageFile = createImageFile(); imageUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", imageFile); takePictureLauncher.launch(imageUri); } catch (IOException e) { Toast.makeText(this, "Ошибка создания файла", Toast.LENGTH_SHORT).show(); } }
    private void pickImageFromGallery() { pickImageLauncher.launch("image/*"); }
    private void showPhoto(Uri uri) { Glide.with(this).load(uri).into(ivLurePhoto); ivLurePhoto.setVisibility(View.VISIBLE); llAddPhotoPlaceholder.setVisibility(View.GONE); }
    private File createImageFile() throws IOException { String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()); String imageFileName = "JPEG_" + timeStamp + "_"; File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES); return File.createTempFile(imageFileName, ".jpg", storageDir); }
    private String getStoragePermission() { return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ? Manifest.permission.READ_MEDIA_IMAGES : Manifest.permission.READ_EXTERNAL_STORAGE; }
    private boolean isStoragePermissionGranted(Map<String, Boolean> permissions) { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return Boolean.TRUE.equals(permissions.get(Manifest.permission.READ_MEDIA_IMAGES)); else return Boolean.TRUE.equals(permissions.get(Manifest.permission.READ_EXTERNAL_STORAGE)); }
}