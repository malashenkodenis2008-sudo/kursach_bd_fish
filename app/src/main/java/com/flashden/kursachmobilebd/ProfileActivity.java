package com.flashden.kursachmobilebd;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.canhub.cropper.CropImageContract;
import com.canhub.cropper.CropImageContractOptions;
import com.canhub.cropper.CropImageOptions;
import com.canhub.cropper.CropImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends BaseActivity {

    private static final String PROFILE_COLLECTION = "aditional_information_for_user";
    private static final String COUNTERS_COLLECTION = "Auto_increment_schetchik_add_inf";
    private static final String PROFILE_COUNTER_DOC = "profile_counter";

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;

    private ImageView ivProfileImage;
    private TextView tvProfileName, tvProfileEmail;
    private EditText etProfileUsername, etProfileFirstName, etProfileLastName, etProfileAge;
    private TextView tvProfileGender;

    private boolean isEditMode = false;
    private MenuItem editMenuItem;

    private final ActivityResultLauncher<CropImageContractOptions> cropImageLauncher =
            registerForActivityResult(new CropImageContract(), result -> {
                if (result.isSuccessful()) {
                    Uri croppedUri = result.getUriContent();
                    if (croppedUri != null) {
                        saveProfileImageLocally(croppedUri);
                    }
                } else {
                    Exception error = result.getError();
                    if (error != null) {
                        // Игнорируем ошибку отмены пользователем
                        if (error.getMessage() != null && !error.getMessage().contains("cancelled")) {
                            Toast.makeText(this, "Ошибка: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                        }
                    }
                }
            });

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {});

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Настройка прозрачности системных баров
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (windowInsetsController != null) {
            windowInsetsController.setAppearanceLightStatusBars(false); // Белые иконки
            windowInsetsController.setAppearanceLightNavigationBars(false);
        }

        setContentView(R.layout.activity_profile);

        userDataManager = UserDataManager.getInstance();

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("");
        }

        Drawable navIcon = toolbar.getNavigationIcon();
        if (navIcon != null) {
            DrawableCompat.setTint(navIcon, Color.WHITE);
            toolbar.setNavigationIcon(navIcon);
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        ivProfileImage = findViewById(R.id.ivProfileImage);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileEmail = findViewById(R.id.tvProfileEmail);
        etProfileUsername = findViewById(R.id.etProfileUsername);
        etProfileFirstName = findViewById(R.id.etProfileFirstName);
        etProfileLastName = findViewById(R.id.etProfileLastName);
        etProfileAge = findViewById(R.id.etProfileAge);
        tvProfileGender = findViewById(R.id.tvProfileGender);

        loadUserData();
        setFieldsEditable(false);
    }

    // === ИСПРАВЛЕННЫЙ МЕТОД ОТКРЫТИЯ ГАЛЕРЕИ (БЕЗ statusBarColor) ===
    private void openGallery() {
        CropImageOptions options = new CropImageOptions();
        options.guidelines = CropImageView.Guidelines.ON;
        options.cropShape = CropImageView.CropShape.OVAL;
        options.aspectRatioX = 1;
        options.aspectRatioY = 1;
        options.fixAspectRatio = true;
        options.activityTitle = "Редактирование";

        // Цвет фона (Темно-серый #2E3341)
        int darkGray = Color.rgb(46, 51, 65);
        options.backgroundColor = darkGray;
        options.toolbarColor = darkGray; // Библиотека возьмет цвет статус-бара отсюда

        // Белые иконки и текст
        options.activityMenuIconColor = Color.WHITE;
        options.toolbarTitleColor = Color.WHITE;
        options.toolbarBackButtonColor = Color.WHITE;
        options.activityMenuTextColor = Color.WHITE;

        CropImageContractOptions contractOptions = new CropImageContractOptions(null, options);
        cropImageLauncher.launch(contractOptions);
    }

    private void saveProfileImageLocally(Uri sourceUri) {
        try {
            File directory = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
            if (directory != null && !directory.exists()) directory.mkdirs();

            String fileName = "profile_" + mAuth.getUid() + "_" + System.currentTimeMillis() + ".jpg";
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

            String localUri = Uri.fromFile(destFile).toString();
            saveImageUrlToFirestore(localUri);
        } catch (Exception e) {
            Toast.makeText(this, "Ошибка сохранения фото", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveImageUrlToFirestore(String url) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        DocumentReference docRef = db.collection(PROFILE_COLLECTION).document(user.getUid());
        Map<String, Object> data = new HashMap<>();
        data.put("profileImageUrl", url);

        docRef.set(data, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    userDataManager.setProfileImageUrl(url);
                    Toast.makeText(ProfileActivity.this, "Фото профиля обновлено", Toast.LENGTH_SHORT).show();
                    Glide.with(ProfileActivity.this).load(url).diskCacheStrategy(DiskCacheStrategy.ALL).into(ivProfileImage);
                });
    }

    private void loadProfileImage() {
        String cachedUrl = userDataManager.getProfileImageUrl();
        if (!TextUtils.isEmpty(cachedUrl)) {
            Glide.with(this).load(cachedUrl).placeholder(R.drawable.ic_menu_profile).diskCacheStrategy(DiskCacheStrategy.ALL).into(ivProfileImage);
        } else {
            ivProfileImage.setImageResource(R.drawable.ic_menu_profile);
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        db.collection(PROFILE_COLLECTION).document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && documentSnapshot.contains("profileImageUrl")) {
                        String imageUrl = documentSnapshot.getString("profileImageUrl");
                        userDataManager.setProfileImageUrl(imageUrl);
                        if (imageUrl != null && !imageUrl.isEmpty()) {
                            Glide.with(this).load(imageUrl).placeholder(R.drawable.ic_menu_profile).diskCacheStrategy(DiskCacheStrategy.ALL).into(ivProfileImage);
                        }
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserData();
        MainActivity.attachVideoTo(this);
    }

    private void loadUserData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            loadProfileImage();
            displayUserData();
        }
    }

    private void displayUserData() {
        FirebaseUser user = mAuth.getCurrentUser();

        String email = userDataManager.getEmail();
        if (TextUtils.isEmpty(email) && user != null) {
            email = user.getEmail();
            userDataManager.setEmail(email);
        }
        tvProfileEmail.setText(email != null ? email : "Нет Email");

        String fNameCache = userDataManager.getFirstName();
        if ("Nil".equals(fNameCache)) fNameCache = "";

        String lNameCache = userDataManager.getLastName();
        if ("Nil".equals(lNameCache)) lNameCache = "";

        etProfileUsername.setText(userDataManager.getUsername());
        etProfileFirstName.setText(fNameCache);
        etProfileLastName.setText(lNameCache);
        etProfileAge.setText(userDataManager.getAge());

        String gender = userDataManager.getGender();
        tvProfileGender.setText(TextUtils.isEmpty(gender) ? "Не указано" : gender);

        if (!TextUtils.isEmpty(fNameCache)) {
            tvProfileName.setText(fNameCache);
        } else if (!TextUtils.isEmpty(userDataManager.getUsername())) {
            tvProfileName.setText(userDataManager.getUsername());
        } else {
            tvProfileName.setText("Пользователь");
        }

        if (user != null) {
            db.collection("Users").document(user.getUid()).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists()) {
                    String uName = userDoc.getString("username");
                    userDataManager.setUsername(uName);
                    etProfileUsername.setText(uName);
                    if (tvProfileName.getText().toString().equals("Пользователь") && !TextUtils.isEmpty(uName)) {
                        tvProfileName.setText(uName);
                    }
                }

                db.collection(PROFILE_COLLECTION).document(user.getUid()).get().addOnSuccessListener(additionalInfoDoc -> {
                    if (additionalInfoDoc.exists()) {
                        String fName = additionalInfoDoc.getString("firstName");
                        if ("Nil".equals(fName)) fName = "";

                        String lName = additionalInfoDoc.getString("lastName");
                        if ("Nil".equals(lName)) lName = "";

                        String ageVal = additionalInfoDoc.getString("age");
                        String genderVal = additionalInfoDoc.getString("gender");

                        userDataManager.setFirstName(fName);
                        userDataManager.setLastName(lName);
                        userDataManager.setAge(ageVal);
                        userDataManager.setGender(genderVal);

                        etProfileFirstName.setText(fName);
                        etProfileLastName.setText(lName);
                        etProfileAge.setText(ageVal);
                        tvProfileGender.setText(TextUtils.isEmpty(genderVal) ? "Не указано" : genderVal);

                        if (!TextUtils.isEmpty(fName)) {
                            tvProfileName.setText(fName);
                        }
                    }
                });
            });
        }
    }

    private void saveProfileChanges() {
        final FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        final String newUsername = etProfileUsername.getText().toString().trim();
        final String firstName = etProfileFirstName.getText().toString().trim();
        final String lastName = etProfileLastName.getText().toString().trim();
        final String age = etProfileAge.getText().toString().trim();
        String gender = tvProfileGender.getText().toString().trim();
        if (gender.equals("Не указано")) gender = "";
        final String finalGender = gender;

        if (!TextUtils.isEmpty(newUsername)) {
            db.collection("Users").document(user.getUid()).update("username", newUsername);
        }

        final DocumentReference profileDocRef = db.collection(PROFILE_COLLECTION).document(user.getUid());
        final DocumentReference counterDocRef = db.collection(COUNTERS_COLLECTION).document(PROFILE_COUNTER_DOC);

        db.runTransaction((Transaction.Function<Void>) transaction -> {
            DocumentSnapshot counterSnap = transaction.get(counterDocRef);
            DocumentSnapshot profileSnap = transaction.get(profileDocRef);

            Map<String, Object> additionalInfo = new HashMap<>();
            additionalInfo.put("firstName", firstName);
            additionalInfo.put("lastName", lastName);
            additionalInfo.put("age", age);
            additionalInfo.put("gender", finalGender);
            additionalInfo.put("email", user.getEmail());

            if (!profileSnap.contains("profile_id")) {
                Long lastId = counterSnap.getLong("last_id");
                if (lastId == null) {
                    throw new FirebaseFirestoreException("Документ-счетчик не найден!", FirebaseFirestoreException.Code.ABORTED);
                }
                long newProfileId = lastId + 1;
                additionalInfo.put("profile_id", newProfileId);
                transaction.update(counterDocRef, "last_id", newProfileId);
            }

            transaction.set(profileDocRef, additionalInfo, SetOptions.merge());
            return null;
        }).addOnSuccessListener(aVoid -> {
            userDataManager.setUsername(newUsername);
            userDataManager.setFirstName(firstName);
            userDataManager.setLastName(lastName);
            userDataManager.setAge(age);
            userDataManager.setGender(finalGender);

            displayUserData();
            Toast.makeText(ProfileActivity.this, "Сохранено", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            Toast.makeText(ProfileActivity.this, "Ошибка сохранения", Toast.LENGTH_SHORT).show();
        });
    }

    private void setFieldsEditable(boolean editable) {
        etProfileUsername.setEnabled(editable);
        etProfileFirstName.setEnabled(editable);
        etProfileLastName.setEnabled(editable);
        etProfileAge.setEnabled(editable);

        if (editable) {
            tvProfileGender.setOnClickListener(v -> showGenderSelectionDialog());
        } else {
            tvProfileGender.setOnClickListener(null);
        }

        if (editMenuItem != null) {
            editMenuItem.setIcon(editable ? R.drawable.ic_profile_save : R.drawable.ic_profile_edit);
            if (editMenuItem.getIcon() != null) {
                DrawableCompat.setTint(editMenuItem.getIcon(), Color.WHITE);
            }
        }
    }

    private void showGenderSelectionDialog() {
        final CharSequence[] items = {"Мужской", "Женский", "Не указывать"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Выберите пол");
        builder.setItems(items, (dialog, which) -> {
            if (which == 2) tvProfileGender.setText("Не указано");
            else tvProfileGender.setText(items[which]);
        });
        builder.show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.profile_menu, menu);
        editMenuItem = menu.findItem(R.id.action_edit);
        MenuItem moreMenuItem = menu.findItem(R.id.action_more);
        if (editMenuItem != null && editMenuItem.getIcon() != null) {
            DrawableCompat.setTint(editMenuItem.getIcon(), Color.WHITE);
        }
        if (moreMenuItem != null && moreMenuItem.getIcon() != null) {
            DrawableCompat.setTint(moreMenuItem.getIcon(), Color.WHITE);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            if (isEditMode) saveProfileChanges();
            finish();
            return true;
        }
        if (id == R.id.action_more) {
            View anchorView = findViewById(R.id.action_more);
            if (anchorView == null) anchorView = findViewById(R.id.toolbar);
            showPopupMenu(anchorView);
            return true;
        }
        if (id == R.id.action_edit) {
            isEditMode = !isEditMode;
            setFieldsEditable(isEditMode);
            if (!isEditMode) saveProfileChanges();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showPopupMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenuInflater().inflate(R.menu.profile_options_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(menuItem -> {
            int id = menuItem.getItemId();
            if (id == R.id.option_select_photo) {
                openGallery();
                return true;
            }
            if (id == R.id.option_save_to_gallery) {
                checkPermissionAndSaveImage();
                return true;
            }
            if (id == R.id.option_logout) {
                logoutUser();
                return true;
            }
            if (id == R.id.option_clear_profile) {
                clearUserProfileData();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void logoutUser() {
        userDataManager.clearData();
        MainActivity.resetVideoBackground();
        mAuth.signOut();
        Intent intent = new Intent(ProfileActivity.this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void clearUserProfileData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        new AlertDialog.Builder(this)
                .setTitle("Очистить профиль")
                .setMessage("Вы уверены? Это удалит имя, фамилию и другие данные.")
                .setPositiveButton("Да", (dialog, which) -> {
                    WriteBatch batch = db.batch();
                    DocumentReference infoRef = db.collection(PROFILE_COLLECTION).document(user.getUid());

                    Map<String, Object> clearData = new HashMap<>();
                    clearData.put("firstName", "Nil");
                    clearData.put("lastName", "Nil");
                    clearData.put("age", null);
                    clearData.put("gender", null);

                    batch.set(infoRef, clearData, SetOptions.merge());

                    batch.commit().addOnSuccessListener(aVoid -> {
                        Toast.makeText(this, "Данные профиля очищены", Toast.LENGTH_SHORT).show();
                        userDataManager.setFirstName("Nil");
                        userDataManager.setLastName("Nil");
                        userDataManager.setAge("");
                        userDataManager.setGender("");
                        displayUserData();
                    });
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void checkPermissionAndSaveImage() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveImageToGallery();
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED) {
                saveImageToGallery();
            } else {
                requestPermissionLauncher.launch(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE});
            }
        }
    }

    private void saveImageToGallery() {
        Drawable drawable = ivProfileImage.getDrawable();
        if (drawable == null || drawable instanceof BitmapDrawable && ((BitmapDrawable) drawable).getBitmap() == null) return;

        Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, "profile_image_" + System.currentTimeMillis() + ".jpg");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/KursachApp");
            values.put(MediaStore.Images.Media.IS_PENDING, 1);
        }
        Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri != null) {
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out != null) bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
                Toast.makeText(this, "Фото сохранено", Toast.LENGTH_SHORT).show();
            } catch (Exception e) {}
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
            }
        }
    }
}