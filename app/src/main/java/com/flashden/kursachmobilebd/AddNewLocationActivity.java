package com.flashden.kursachmobilebd;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButtonToggleGroup;

public class AddNewLocationActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_new_location);

        ImageButton btnBack = findViewById(R.id.btn_back);
        TextView btnOk = findViewById(R.id.btn_ok);
        MaterialButtonToggleGroup toggleGroup = findViewById(R.id.toggleGroupWaterType);

        // Устанавливаем "Река" как выбранный по умолчанию
        toggleGroup.check(R.id.btnRiver);

        btnBack.setOnClickListener(v -> finish());
        btnOk.setOnClickListener(v -> {
            Toast.makeText(this, "Сохранение места в разработке", Toast.LENGTH_SHORT).show();
            // Здесь будет логика сохранения данных
            finish();
        });
    }
}