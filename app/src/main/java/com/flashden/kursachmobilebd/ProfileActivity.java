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
import androidx.appcompat.app.AlertDialog;
// import androidx.appcompat.app.AppCompatActivity; // Удалено
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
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
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

public class ProfileActivity extends BaseActivity {

    private static final String PROFILE_COLLECTION = "aditional_information_for_user";
    private static final String COUNTERS_COLLECTION = "Auto_increment_schetchik_add_inf";
    private static final String PROFILE_COUNTER_DOC = "profile_counter";

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private StorageReference storageReference;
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
                        uploadImageToFirebase(croppedUri);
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
        storageReference = FirebaseStorage.getInstance().getReference();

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

    private void uploadImageToFirebase(Uri imageUri) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        StorageReference fileRef = storageReference.child("profile_images").child(user.getUid() + ".jpg");

        Toast.makeText(this, "Загрузка фото...", Toast.LENGTH_SHORT).show();
        fileRef.putFile(imageUri)
                .addOnSuccessListener(taskSnapshot -> {
                    fileRef.getDownloadUrl().addOnSuccessListener(uri -> {
                        String imageUrl = uri.toString();
                        saveImageUrlToFirestore(imageUrl);
                    });
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Ошибка загрузки фото", Toast.LENGTH_SHORT).show();
                });
    }

    private void saveImageUrlToFirestore(String url) {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        DocumentReference docRef = db.collection(PROFILE_COLLECTION).document(user.getUid());
        Map<String, Object> data = new HashMap<>();
        data.put("profileImageUrl", url);

        docRef.set(data, SetOptions.merge())
                .addOnSuccessListener(aVoid -> {
                    userDataManager.setProfileImageUrl(url); // Кэшируем URL
                    Toast.makeText(ProfileActivity.this, "Фото профиля обновлено", Toast.LENGTH_SHORT).show();
                    Glide.with(ProfileActivity.this).load(url).diskCacheStrategy(DiskCacheStrategy.ALL).into(ivProfileImage);
                });
    }

    private void loadProfileImage() {
        // Сначала пробуем из кэша
        String cachedUrl = userDataManager.getProfileImageUrl();
        if (!TextUtils.isEmpty(cachedUrl)) {
            Glide.with(this)
                    .load(cachedUrl)
                    .placeholder(R.drawable.ic_menu_profile)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .into(ivProfileImage);
        } else {
            ivProfileImage.setImageResource(R.drawable.ic_menu_profile);
        }

        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) return;

        // Потом обновляем из сети
        db.collection(PROFILE_COLLECTION).document(user.getUid()).get()
                .addOnSuccessListener(documentSnapshot -> {
                    if (documentSnapshot.exists() && documentSnapshot.contains("profileImageUrl")) {
                        String imageUrl = documentSnapshot.getString("profileImageUrl");
                        userDataManager.setProfileImageUrl(imageUrl); // Обновляем кэш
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

        // --- 1. ЛОГИКА ОТОБРАЖЕНИЯ EMAIL (ГАРАНТИРОВАННО) ---
        String email = userDataManager.getEmail();
        if (TextUtils.isEmpty(email) && user != null) {
            email = user.getEmail();
            userDataManager.setEmail(email); // Сохраняем в кэш
        }
        tvProfileEmail.setText(email != null ? email : "Нет Email");

        // --- 2. ЗАГРУЗКА ИЗ КЭША ТЕКСТОВЫХ ПОЛЕЙ ---
        etProfileUsername.setText(userDataManager.getUsername());
        etProfileFirstName.setText(userDataManager.getFirstName());
        etProfileLastName.setText(userDataManager.getLastName());
        etProfileAge.setText(userDataManager.getAge());

        String gender = userDataManager.getGender();
        tvProfileGender.setText(TextUtils.isEmpty(gender) ? "Не указано" : gender);

        // --- 3. ЛОГИКА ОТОБРАЖЕНИЯ ИМЕНИ В ЗАГОЛОВКЕ (ЧТОБЫ НЕ БЫЛО Nil) ---
        String firstName = userDataManager.getFirstName();
        String username = userDataManager.getUsername();

        if (!TextUtils.isEmpty(firstName) && !firstName.equals("Nil")) {
            tvProfileName.setText(firstName);
        } else if (!TextUtils.isEmpty(username) && !username.equals("Nil")) {
            tvProfileName.setText(username);
        } else {
            tvProfileName.setText("Пользователь");
        }

        // --- 4. ОБНОВЛЕНИЕ ИЗ FIREBASE (ФОНОВОЕ) ---
        if (user != null) {
            db.collection("Users").document(user.getUid()).get().addOnSuccessListener(userDoc -> {
                if (userDoc.exists()) {
                    String uName = userDoc.getString("username");
                    userDataManager.setUsername(uName);
                    etProfileUsername.setText(uName);

                    // Если имя еще не установлено, ставим username
                    if (tvProfileName.getText().toString().equals("Пользователь") && !TextUtils.isEmpty(uName)) {
                        tvProfileName.setText(uName);
                    }
                }

                db.collection(PROFILE_COLLECTION).document(user.getUid()).get().addOnSuccessListener(additionalInfoDoc -> {
                    if (additionalInfoDoc.exists()) {
                        String fName = additionalInfoDoc.getString("firstName");
                        String lName = additionalInfoDoc.getString("lastName");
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

                        if (!TextUtils.isEmpty(fName) && !fName.equals("Nil")) {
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
        if (gender.equals("Не указано")) {
            gender = "";
        }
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
            Log.d("Firestore", "Транзакция сохранения профиля успешно завершена.");

            // Обновляем кэш
            userDataManager.setUsername(newUsername);
            userDataManager.setFirstName(firstName);
            userDataManager.setLastName(lastName);
            userDataManager.setAge(age);
            userDataManager.setGender(finalGender);

            displayUserData();
            Toast.makeText(ProfileActivity.this, "Сохранено", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> {
            Log.w("Firestore", "Транзакция сохранения профиля провалена.", e);
            Toast.makeText(ProfileActivity.this, "Ошибка сохранения данных.", Toast.LENGTH_SHORT).show();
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
            if (which == 2) {
                tvProfileGender.setText("Не указано");
            } else {
                tvProfileGender.setText(items[which]);
            }
        });
        builder.show();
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
        Drawable drawable = ivProfileImage.getDrawable();
        if (drawable == null || drawable instanceof BitmapDrawable && ((BitmapDrawable) drawable).getBitmap() == null) {
            Toast.makeText(this, "Изображение еще не загружено", Toast.LENGTH_SHORT).show();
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