package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RegisterActivity extends BaseActivity {

    private static final String TAG = "RegisterActivity";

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
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat windowInsetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (windowInsetsController != null) {
            windowInsetsController.setAppearanceLightStatusBars(false);
            windowInsetsController.setAppearanceLightNavigationBars(false);
        }

        setContentView(R.layout.activity_register);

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

        btnRegister.setEnabled(false);
        Toast.makeText(this, "Регистрация...", Toast.LENGTH_SHORT).show();

        // Очищаем старый кэш перед новой регистрацией
        UserDataManager.getInstance().clearData();

        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "createUserWithEmail:success");
                        FirebaseUser user = mAuth.getCurrentUser();

                        if (user != null) {
                            sendVerificationEmail(user, email);
                            saveUserDataToFirestore(user, username, email);
                        }
                    } else {
                        btnRegister.setEnabled(true);
                        String errorMsg = "Ошибка регистрации";
                        if (task.getException() != null) {
                            errorMsg = task.getException().getMessage();
                        }
                        Log.w(TAG, "createUserWithEmail:failure", task.getException());
                        Toast.makeText(RegisterActivity.this, "Ошибка: " + errorMsg, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void sendVerificationEmail(FirebaseUser user, String email) {
        user.sendEmailVerification()
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(RegisterActivity.this, "Письмо отправлено на " + email, Toast.LENGTH_LONG).show();
                        Intent intent = new Intent(RegisterActivity.this, VerifyEmailActivity.class);
                        intent.putExtra("USER_EMAIL", email);
                        startActivity(intent);
                        finish();
                    } else {
                        Toast.makeText(RegisterActivity.this, "Не удалось отправить письмо.", Toast.LENGTH_SHORT).show();
                        btnRegister.setEnabled(true);
                    }
                });
    }

    private void saveUserDataToFirestore(FirebaseUser user, String username, String email) {
        String uid = user.getUid();

        // 1. Сохраняем в коллекцию Users
        DocumentReference df = db.collection("Users").document(uid);
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("username", username);
        userInfo.put("email", email);
        userInfo.put("password", generateHash());
        df.set(userInfo);

        // 2. Создаем документ городов
        Map<String, Object> userCitiesData = new HashMap<>();
        db.collection("user_cities").document(uid).set(userCitiesData);

        // 3. Сохраняем доп. информацию (ИСПРАВЛЕНО: Nil заменен на username)
        Map<String, Object> additionalInfoData = new HashMap<>();
        additionalInfoData.put("email", email);
        // ВАЖНО: Ставим никнейм как имя по умолчанию, чтобы не было "Nil"
        additionalInfoData.put("firstName", username);
        additionalInfoData.put("lastName", ""); // Пустая строка лучше, чем "Nil"

        // Сразу сохраняем в кэш, чтобы отобразилось мгновенно
        UserDataManager.getInstance().setUsername(username);
        UserDataManager.getInstance().setFirstName(username);
        UserDataManager.getInstance().setEmail(email);

        db.collection("aditional_information_for_user").document(uid).set(additionalInfoData);

        createFishermanGuideForUser(uid);
    }

    private void createFishermanGuideForUser(String uid) {
        String[] categories = {"Рыбы", "Катушки", "Удилища", "Лески"};
        for (String category : categories) {
            Map<String, Object> guideCategory = new HashMap<>();
            guideCategory.put("user_id", uid);
            guideCategory.put("category_name", category);
            db.collection("fishermans_guide").add(guideCategory);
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
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            return UUID.randomUUID().toString();
        }
    }
}