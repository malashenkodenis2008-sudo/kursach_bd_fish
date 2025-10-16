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
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.WindowCompat;
import com.bumptech.glide.Glide;
import com.bumptech.glide.signature.ObjectKey;
import com.canhub.cropper.CropImageContract;
import com.canhub.cropper.CropImageContractOptions;
import com.canhub.cropper.CropImageOptions;
import com.canhub.cropper.CropImageView;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.Transaction;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ProfileActivity extends AppCompatActivity {

    private static final String PROFILE_COLLECTION = "aditional_information_for_user";
    // =======================================================
    //     ВОТ ГЛАВНОЕ ИЗМЕНЕНИЕ: Новое имя коллекции
    // =======================================================
    private static final String COUNTERS_COLLECTION = "Auto_increment_schetchik_add_inf";
    private static final String PROFILE_COUNTER_DOC = "profile_counter";

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;

    private ImageView ivProfileImage;
    private TextView tvProfileName, tvProfileEmail;
    private EditText etProfileUsername, etProfileFirstName, etProfileLastName, etProfileAge, etProfileGender;

    private boolean isEditMode = false;
    private MenuItem editMenuItem;

    private final ActivityResultLauncher<CropImageContractOptions> cropImageLauncher =
            registerForActivityResult(new CropImageContract(), result -> {
                if (result.isSuccessful()) {
                    Uri croppedUri = result.getUriContent();
                    if (croppedUri != null) {
                        saveImageLocally(croppedUri);
                        loadLocalProfileImage();
                    }
                } else {
                    Exception error = result.getError();
                    if (error != null) {
                        Toast.makeText(this, "Ошибка обрезки: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<String[]> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {});


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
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
        etProfileGender = findViewById(R.id.etProfileGender);

        loadUserData();
        setFieldsEditable(false);
    }

    @Override
    protected void onResume() {
        super.onResume();
        displayUserData();
    }

    private File getLocalProfileImageFile() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            return null;
        }
        return new File(getFilesDir(), user.getUid() + ".jpg");
    }

    private void loadUserData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            loadLocalProfileImage();

            if (userDataManager.username != null) {
                displayUserData();
                return;
            }

            db.collection("Users").document(user.getUid()).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists()) {
                    userDataManager.username = userDoc.getString("username");
                }
                db.collection(PROFILE_COLLECTION).document(user.getUid()).get().addOnSuccessListener(additionalInfoDoc -> {
                    if (additionalInfoDoc.exists()) {
                        userDataManager.firstName = additionalInfoDoc.getString("firstName");
                        userDataManager.lastName = additionalInfoDoc.getString("lastName");
                        userDataManager.age = additionalInfoDoc.getString("age");
                        userDataManager.gender = additionalInfoDoc.getString("gender");
                    }
                    displayUserData();
                });
            });
        }
    }

    private void displayUserData() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvProfileEmail.setText(user.getEmail());
        }

        etProfileUsername.setText(userDataManager.username);
        etProfileFirstName.setText(userDataManager.firstName);
        etProfileLastName.setText(userDataManager.lastName);
        etProfileAge.setText(userDataManager.age);
        etProfileGender.setText(userDataManager.gender);

        if (!TextUtils.isEmpty(userDataManager.firstName)) {
            tvProfileName.setText(userDataManager.firstName);
        } else {
            tvProfileName.setText(userDataManager.username);
        }
    }

    private void saveProfileChanges() {
        final FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        final String newUsername = etProfileUsername.getText().toString().trim();
        final String firstName = etProfileFirstName.getText().toString().trim();
        final String lastName = etProfileLastName.getText().toString().trim();
        final String age = etProfileAge.getText().toString().trim();
        final String gender = etProfileGender.getText().toString().trim();

        // Обновляем локальные данные
        userDataManager.username = newUsername;
        userDataManager.firstName = firstName;
        userDataManager.lastName = lastName;
        userDataManager.age = age;
        userDataManager.gender = gender;

        // Обновляем никнейм в коллекции Users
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
            additionalInfo.put("gender", gender);
            additionalInfo.put("email", user.getEmail());

            // Проверяем, есть ли у пользователя уже profile_id
            if (!profileSnap.contains("profile_id")) {
                // Если ID нет, значит это первая запись. Генерируем новый ID.
                Long lastId = counterSnap.getLong("last_id");
                if (lastId == null) {
                    throw new FirebaseFirestoreException("Документ-счетчик не найден или поле last_id отсутствует!", FirebaseFirestoreException.Code.ABORTED);
                }
                long newProfileId = lastId + 1;

                // Добавляем новый ID в данные пользователя
                additionalInfo.put("profile_id", newProfileId);

                // Обновляем счетчик в базе
                transaction.update(counterDocRef, "last_id", newProfileId);
            }

            // Сохраняем/обновляем все данные профиля
            transaction.set(profileDocRef, additionalInfo, SetOptions.merge());

            return null; // Транзакция завершена успешно
        }).addOnSuccessListener(aVoid -> {
            Log.d("Firestore", "Транзакция сохранения профиля успешно завершена.");
            displayUserData();
        }).addOnFailureListener(e -> {
            Log.w("Firestore", "Транзакция сохранения профиля провалена.", e);
            Toast.makeText(ProfileActivity.this, "Ошибка сохранения данных.", Toast.LENGTH_SHORT).show();
        });
    }

    private void saveImageLocally(Uri sourceUri) {
        File outputFile = getLocalProfileImageFile();
        if (outputFile == null) return;

        try (InputStream inputStream = getContentResolver().openInputStream(sourceUri)) {
            try (OutputStream outputStream = new FileOutputStream(outputFile)) {
                byte[] buf = new byte[1024];
                int len;
                while ((len = inputStream.read(buf)) > 0) {
                    outputStream.write(buf, 0, len);
                }
                Toast.makeText(this, "Фото профиля обновлено", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e("SaveImageLocally", "Ошибка сохранения фото: ", e);
            Toast.makeText(this, "Не удалось сохранить фото", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadLocalProfileImage() {
        File imageFile = getLocalProfileImageFile();
        if (imageFile != null && imageFile.exists()) {
            Glide.with(this)
                    .load(imageFile)
                    .signature(new ObjectKey(imageFile.lastModified()))
                    .into(ivProfileImage);
        } else {
            ivProfileImage.setImageResource(R.drawable.ic_menu_profile);
        }
    }

    private void openGallery() {
        CropImageOptions options = new CropImageOptions();
        options.guidelines = CropImageView.Guidelines.ON;
        options.cropShape = CropImageView.CropShape.OVAL;
        options.aspectRatioX = 1;
        options.aspectRatioY = 1;
        options.fixAspectRatio = true;
        options.activityTitle = "Редактирование";
        options.activityMenuTextColor = Color.WHITE;
        options.toolbarBackButtonColor = Color.WHITE;
        options.backgroundColor = Color.parseColor("#2E3341");
        options.toolbarColor = Color.parseColor("#2E3341");
        options.toolbarTitleColor = Color.WHITE;
        CropImageContractOptions contractOptions = new CropImageContractOptions(null, options);
        cropImageLauncher.launch(contractOptions);
    }

    private void setFieldsEditable(boolean editable) {
        etProfileUsername.setEnabled(editable);
        etProfileFirstName.setEnabled(editable);
        etProfileLastName.setEnabled(editable);
        etProfileAge.setEnabled(editable);
        etProfileGender.setEnabled(editable);

        if (editMenuItem != null) {
            editMenuItem.setIcon(editable ? R.drawable.ic_profile_save : R.drawable.ic_profile_edit);

            if (editMenuItem.getIcon() != null) {
                DrawableCompat.setTint(editMenuItem.getIcon(), Color.WHITE);
            }
        }

        if (editable) {
            etProfileUsername.requestFocus();
        }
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
            if (!isEditMode) {
                saveProfileChanges();
                Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Режим редактирования", Toast.LENGTH_SHORT).show();
            }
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
        File imageFile = getLocalProfileImageFile();
        if (imageFile == null || !imageFile.exists()) {
            Toast.makeText(this, "Изображение еще не загружено", Toast.LENGTH_SHORT).show();
            return;
        }
        Drawable drawable = ivProfileImage.getDrawable();
        if (drawable == null) {
            return;
        }
        Bitmap bitmap = getBitmapFromDrawable(drawable);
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
                if (out != null) {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out);
                    Toast.makeText(this, "Фото сохранено в галерею", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Toast.makeText(this, "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                Log.e("SaveImageError", "Could not save bitmap.", e);
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
            }
        }
    }
    private Bitmap getBitmapFromDrawable(@NonNull Drawable drawable) {
        if (drawable instanceof BitmapDrawable) {
            return ((BitmapDrawable) drawable).getBitmap();
        }
        int width = !drawable.getBounds().isEmpty() ? drawable.getBounds().width() : drawable.getIntrinsicWidth();
        int height = !drawable.getBounds().isEmpty() ? drawable.getBounds().height() : drawable.getIntrinsicHeight();
        if (width <= 0) width = 1;
        if (height <= 0) height = 1;
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
        return bitmap;
    }
}