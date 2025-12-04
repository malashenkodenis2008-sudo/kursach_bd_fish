package com.flashden.kursachmobilebd;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.bumptech.glide.Glide;
import java.text.SimpleDateFormat;
import java.util.Locale;

public class CatchDetailActivity extends AppCompatActivity {

    private ImageView ivCatchPhoto;
    private TextView tvWeight, tvLength, tvDateTime, tvLure, tvLocation, tvNotes, toolbarTitle;
    private LinearLayout notesContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Убираем белые полосы и делаем прозрачный статус-бар
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_catch_detail);

        // Настраиваем отступы
        setupWindowInsets();

        // Настраиваем тулбар и кнопку назад
        setupToolbar();

        // Инициализация View
        ivCatchPhoto = findViewById(R.id.ivCatchPhoto);
        tvWeight = findViewById(R.id.tvWeight);
        tvLength = findViewById(R.id.tvLength);
        tvDateTime = findViewById(R.id.tvDateTime);
        tvLure = findViewById(R.id.tvLure);
        tvLocation = findViewById(R.id.tvLocation);
        tvNotes = findViewById(R.id.tvNotes);
        toolbarTitle = findViewById(R.id.toolbar_title);
        notesContainer = findViewById(R.id.notes_container);

        // Получаем данные
        CatchRecord catchRecord = (CatchRecord) getIntent().getSerializableExtra("CATCH_RECORD");
        if (catchRecord != null) {
            populateUI(catchRecord);
        }
    }

    private void setupToolbar() {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }
        // ВАЖНО: Это чинит кнопку "Назад"
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void setupWindowInsets() {
        View root = findViewById(R.id.detail_root);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

                // Отступ для шапки
                findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);
                // Отступ для контента снизу
                findViewById(R.id.scroll_content).setPadding(0, 0, 0, bottomInset);

                return insets;
            });
        }
    }

    private void populateUI(CatchRecord record) {
        // 1. Заголовок (Вид рыбы)
        toolbarTitle.setText(record.getSpecies());

        // 2. Фото
        Glide.with(this)
                .load(record.getImageUrl())
                .placeholder(R.drawable.ic_fish_placeholder_gray)
                .into(ivCatchPhoto);

        // 3. Вес и Длина
        tvWeight.setText(String.format(new Locale("ru"), "%.1f кг", record.getWeight()));
        tvLength.setText(String.format(new Locale("ru"), "%.2f м", record.getLength()));

        // 4. Дата
        if (record.getDateOfCapture() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("d MMMM yyyy 'г.'", new Locale("ru"));
            tvDateTime.setText(sdf.format(record.getDateOfCapture()));
        }

        // 5. Приманка
        if (!TextUtils.isEmpty(record.getBait())) {
            tvLure.setText(record.getBait());
        } else {
            tvLure.setText("Не указано");
        }

        // 6. Место
        if (!TextUtils.isEmpty(record.getPlace())) {
            tvLocation.setText(record.getPlace());
        } else {
            tvLocation.setText("Не указано");
        }

        // 7. Заметки (Скрываем контейнер, если пусто)
        if (!TextUtils.isEmpty(record.getNotes())) {
            notesContainer.setVisibility(View.VISIBLE);
            tvNotes.setText(record.getNotes());
        } else {
            notesContainer.setVisibility(View.GONE);
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        // Дублирующая проверка для надежности
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}