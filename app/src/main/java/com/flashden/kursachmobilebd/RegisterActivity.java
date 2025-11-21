package com.flashden.kursachmobilebd;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log; // <-- Добавьте этот импорт, если его нет
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class RegisterActivity extends AppCompatActivity {

    private EditText etUsername;
    private EditText etRegisterEmail;
    private EditText etRegisterPassword;
    private EditText etConfirmPassword;
    private Button btnRegister;
    private TextView tvLoginRedirect;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_register);

        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        View root = findViewById(R.id.register_root);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
                v.setPadding(v.getPaddingLeft(), topInset, v.getPaddingRight(), bottomInset);
                return insets;
            });
        }

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        etUsername = findViewById(R.id.etUsername);
        etRegisterEmail = findViewById(R.id.etEmail);
        etRegisterPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvLoginRedirect = findViewById(R.id.tvLoginLink);

        btnRegister.setOnClickListener(v -> registerUser());
        tvLoginRedirect.setOnClickListener(v -> {
            startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
            finish();
        });
    }

    private void registerUser() {
        String username = etUsername.getText().toString().trim();
        String email = etRegisterEmail.getText().toString().trim();
        String password = etRegisterPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        if (username.isEmpty() || email.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()) {
            Toast.makeText(this, "Пожалуйста, заполните все поля", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!password.equals(confirmPassword)) {
            Toast.makeText(this, "Пароли не совпадают", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            String uid = user.getUid();
                            DocumentReference df = db.collection("Users").document(uid);
                            Map<String, Object> userInfo = new HashMap<>();

                            userInfo.put("username", username);
                            userInfo.put("email", email);

                            String fakePasswordHash = generateHash();
                            userInfo.put("password", fakePasswordHash);

                            df.set(userInfo).addOnSuccessListener(aVoid -> {

                                DocumentReference userCitiesDocRef = db.collection("user_cities").document(uid);

                                Map<String, Object> userCitiesData = new HashMap<>();
                                userCitiesDocRef.set(userCitiesData);

                                DocumentReference additionalInfoDocRef = db.collection("aditional_information_for_user").document(uid);
                                Map<String, Object> additionalInfoData = new HashMap<>();
                                additionalInfoData.put("email", email);
                                additionalInfoDocRef.set(additionalInfoData);

                                // ===== НОВЫЙ КОД ЗДЕСЬ =====
                                // Создаем 4 категории справочника для нового пользователя
                                createFishermanGuideForUser(uid);
                                // ===== КОНЕЦ НОВОГО КОДА =====

                                user.sendEmailVerification().addOnCompleteListener(verificationTask -> {
                                    if (verificationTask.isSuccessful()) {
                                        Toast.makeText(RegisterActivity.this, "Письмо для подтверждения отправлено.", Toast.LENGTH_LONG).show();
                                        Intent intent = new Intent(RegisterActivity.this, VerifyEmailActivity.class);
                                        intent.putExtra("USER_EMAIL", email);
                                        startActivity(intent);
                                        finish();
                                    } else {
                                        Toast.makeText(RegisterActivity.this, "Не удалось отправить письмо.", Toast.LENGTH_LONG).show();
                                    }
                                });
                            }).addOnFailureListener(e -> Toast.makeText(RegisterActivity.this, "Ошибка сохранения данных пользователя.", Toast.LENGTH_SHORT).show());
                        }
                    } else {
                        Toast.makeText(RegisterActivity.this, "Ошибка регистрации: " + Objects.requireNonNull(task.getException()).getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }

    // НОВЫЙ МЕТОД ДЛЯ СОЗДАНИЯ СПРАВОЧНИКА
    private void createFishermanGuideForUser(String uid) {
        String[] categories = {"Рыбы", "Катушки", "Удилища", "Лески"};

        for (String category : categories) {
            Map<String, Object> guideCategory = new HashMap<>();
            guideCategory.put("user_id", uid);
            guideCategory.put("category_name", category);

            db.collection("fishermans_guide").add(guideCategory)
                    .addOnSuccessListener(documentReference -> {
                        Log.d("Firestore", "Категория '" + category + "' добавлена для пользователя " + uid);
                    })
                    .addOnFailureListener(e -> {
                        Log.w("Firestore", "Ошибка добавления категории '" + category + "'", e);
                    });
        }
    }

    private String generateHash() {
        try {
            String randomString = UUID.randomUUID().toString();
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(randomString.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(2 * encodedhash.length);
            for (byte b : encodedhash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return UUID.randomUUID().toString();
        }
    }
}