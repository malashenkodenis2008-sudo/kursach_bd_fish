package com.flashden.kursachmobilebd;

import android.app.Application;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreSettings;

public class App extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // 1. Инициализируем менеджер данных
        UserDataManager.getInstance().init(this);

        // 2. Включаем оффлайн-кэширование для Firestore
        // (Оно включено по умолчанию, но здесь мы можем задать размер кэша)
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        FirebaseFirestoreSettings settings = new FirebaseFirestoreSettings.Builder()
                .setPersistenceEnabled(true) // Принудительно включаем оффлайн
                .setCacheSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED) // Неограниченный кэш
                .build();
        db.setFirestoreSettings(settings);
    }
}