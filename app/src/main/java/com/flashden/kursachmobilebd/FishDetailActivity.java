package com.flashden.kursachmobilebd;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
// import androidx.appcompat.app.AppCompatActivity; // Удалено
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class FishDetailActivity extends BaseActivity {

    public static final String EXTRA_FISH_NAME = "extra_fish_name";
    public static final String EXTRA_FISH_IMAGE_NAME = "extra_fish_image_name";
    private static final String TAG = "FishDetailActivity";

    private FirebaseFirestore db;
    private ProgressBar progressBar;
    private TextView tvToolbarTitle, tvAppearance, tvDiet, tvLifestyle, tvReproduction, tvFishingFeatures;
    private ImageView ivFishDetailImage;
    private String fishImageName;

    // Настройки шрифта
    private int currentFontSize = 14;
    private float currentLineSpacing = 1.2f;
    private static final float MIN_CONTRAST = 0.20f;
    private static final float MAX_CONTRAST = 1.0f;
    private static final float CONTRAST_STEP = 0.05f;
    private float currentContrast = 1.0f;

    private Handler fontChangeHandler, spacingChangeHandler, contrastChangeHandler;
    private Runnable increaseFontRunnable, decreaseFontRunnable;
    private Runnable increaseSpacingRunnable, decreaseSpacingRunnable;
    private Runnable increaseContrastRunnable, decreaseContrastRunnable;

    private PopupWindow settingsPopupWindow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setNavigationBarColor(Color.parseColor("#0F172A"));
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_fish_detail);

        db = FirebaseFirestore.getInstance();
        String fishName = getIntent().getStringExtra(EXTRA_FISH_NAME);
        fishImageName = getIntent().getStringExtra(EXTRA_FISH_IMAGE_NAME);

        if (fishName == null || fishName.isEmpty()) {
            Toast.makeText(this, "Ошибка: не указана рыба", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        initViews();
        setupToolbar(fishName);
        applyInitialSettings();

        View root = findViewById(R.id.main_content_fish_detail);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);
            v.setPadding(0, 0, 0, bottomInset);
            return insets;
        });

        loadFishDetails(fishName);
    }

    @Override
    protected void onResume() {
        super.onResume();
        MainActivity.attachVideoTo(this);
    }

    private void initViews() {
        progressBar = findViewById(R.id.progressBarDetail);
        tvToolbarTitle = findViewById(R.id.tvToolbarTitle);
        ivFishDetailImage = findViewById(R.id.ivFishDetailImage);
        tvAppearance = findViewById(R.id.tvAppearance);
        tvDiet = findViewById(R.id.tvDiet);
        tvLifestyle = findViewById(R.id.tvLifestyle);
        tvReproduction = findViewById(R.id.tvReproduction);
        tvFishingFeatures = findViewById(R.id.tvFishingFeatures);
    }

    private void setupToolbar(String title) {
        Toolbar toolbar = findViewById(R.id.toolbar_fish_detail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setHomeButtonEnabled(true);
        }
        tvToolbarTitle.setText(title);
        toolbar.setNavigationOnClickListener(v -> finish());

        ImageButton settingsButton = findViewById(R.id.btn_settings_fish_detail);
        settingsButton.setOnClickListener(this::showCustomPopupWindow);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showCustomPopupWindow(View anchor) {
        LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View popupView = inflater.inflate(R.layout.popup_settings_layout, null);

        settingsPopupWindow = new PopupWindow(popupView, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true);
        settingsPopupWindow.setElevation(20);

        popupView.findViewById(R.id.option_font).setOnClickListener(v -> {
            settingsPopupWindow.dismiss();
            showFontControlPopup(anchor);
        });

        popupView.findViewById(R.id.option_spacing).setOnClickListener(v -> {
            settingsPopupWindow.dismiss();
            showSpacingControlPopup(anchor);
        });

        popupView.findViewById(R.id.option_contrast).setOnClickListener(v -> {
            settingsPopupWindow.dismiss();
            showContrastControlPopup(anchor);
        });

        settingsPopupWindow.showAsDropDown(anchor, -16, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showFontControlPopup(View anchor) {
        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_font_control, null);
        final PopupWindow fontPopupWindow = new PopupWindow(popupView, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true);
        fontPopupWindow.setElevation(20);

        TextView tvFontSizeDisplay = popupView.findViewById(R.id.tv_font_size_display);
        Runnable updateDisplay = () -> tvFontSizeDisplay.setText("Шрифт: " + currentFontSize);
        updateDisplay.run();

        fontChangeHandler = new Handler();
        increaseFontRunnable = () -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); updateDisplay.run(); fontChangeHandler.postDelayed(increaseFontRunnable, 100); } };
        decreaseFontRunnable = () -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); updateDisplay.run(); fontChangeHandler.postDelayed(decreaseFontRunnable, 100); } };

        popupView.findViewById(R.id.btn_increase_font).setOnClickListener(v -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); updateDisplay.run(); } });
        popupView.findViewById(R.id.btn_increase_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(increaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(increaseFontRunnable); return false; });

        popupView.findViewById(R.id.btn_decrease_font).setOnClickListener(v -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); updateDisplay.run(); } });
        popupView.findViewById(R.id.btn_decrease_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(decreaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(decreaseFontRunnable); return false; });

        fontPopupWindow.showAsDropDown(anchor, -16, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showSpacingControlPopup(View anchor) {
        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_spacing_control, null);
        final PopupWindow spacingPopupWindow = new PopupWindow(popupView, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true);
        spacingPopupWindow.setElevation(20);

        TextView tvSpacingDisplay = popupView.findViewById(R.id.tv_spacing_display);
        Runnable updateDisplay = () -> tvSpacingDisplay.setText(String.format(Locale.US, "Интервал: %.1f", currentLineSpacing));
        updateDisplay.run();

        spacingChangeHandler = new Handler();
        increaseSpacingRunnable = () -> { if (currentLineSpacing < 2.0f) { currentLineSpacing += 0.1f; applyLineSpacing(); updateDisplay.run(); spacingChangeHandler.postDelayed(increaseSpacingRunnable, 100); } };
        decreaseSpacingRunnable = () -> { if (currentLineSpacing > 1.0f) { currentLineSpacing -= 0.1f; applyLineSpacing(); updateDisplay.run(); spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 100); } };

        popupView.findViewById(R.id.btn_increase_spacing).setOnClickListener(v -> { if (currentLineSpacing < 2.0f) { currentLineSpacing += 0.1f; applyLineSpacing(); updateDisplay.run(); } });
        popupView.findViewById(R.id.btn_increase_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(increaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(increaseSpacingRunnable); return false; });

        popupView.findViewById(R.id.btn_decrease_spacing).setOnClickListener(v -> { if (currentLineSpacing > 1.0f) { currentLineSpacing -= 0.1f; applyLineSpacing(); updateDisplay.run(); } });
        popupView.findViewById(R.id.btn_decrease_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(decreaseSpacingRunnable); return false; });

        spacingPopupWindow.showAsDropDown(anchor, -16, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showContrastControlPopup(View anchor) {
        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_contrast_control, null);
        final PopupWindow contrastPopupWindow = new PopupWindow(popupView, LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT, true);
        contrastPopupWindow.setElevation(20);

        TextView tvContrastDisplay = popupView.findViewById(R.id.tv_contrast_display);
        Runnable updateDisplay = () -> tvContrastDisplay.setText(String.format(Locale.US, "Контраст: %.2f", currentContrast));
        updateDisplay.run();

        contrastChangeHandler = new Handler();
        increaseContrastRunnable = () -> {
            if (currentContrast < MAX_CONTRAST) {
                currentContrast = Math.min(MAX_CONTRAST, currentContrast + CONTRAST_STEP);
                applyContrast();
                updateDisplay.run();
                contrastChangeHandler.postDelayed(increaseContrastRunnable, 100);
            }
        };
        decreaseContrastRunnable = () -> {
            if (currentContrast > MIN_CONTRAST) {
                currentContrast = Math.max(MIN_CONTRAST, currentContrast - CONTRAST_STEP);
                applyContrast();
                updateDisplay.run();
                contrastChangeHandler.postDelayed(decreaseContrastRunnable, 100);
            }
        };

        popupView.findViewById(R.id.btn_increase_contrast).setOnClickListener(v -> {
            if (currentContrast < MAX_CONTRAST) {
                currentContrast = Math.min(MAX_CONTRAST, currentContrast + CONTRAST_STEP);
                applyContrast();
                updateDisplay.run();
            }
        });
        popupView.findViewById(R.id.btn_increase_contrast).setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(increaseContrastRunnable, 500);
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(increaseContrastRunnable);
            return false;
        });

        popupView.findViewById(R.id.btn_decrease_contrast).setOnClickListener(v -> {
            if (currentContrast > MIN_CONTRAST) {
                currentContrast = Math.max(MIN_CONTRAST, currentContrast - CONTRAST_STEP);
                applyContrast();
                updateDisplay.run();
            }
        });
        popupView.findViewById(R.id.btn_decrease_contrast).setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(decreaseContrastRunnable, 500);
            if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(decreaseContrastRunnable);
            return false;
        });

        contrastPopupWindow.showAsDropDown(anchor, -16, 0);
    }

    private void applyInitialSettings() {
        applyFontSize();
        applyLineSpacing();
        applyContrast();
    }

    private void applyFontSize() {
        TextView[] textViews = {tvAppearance, tvDiet, tvLifestyle, tvReproduction, tvFishingFeatures};
        for (TextView tv : textViews) {
            if (tv != null) tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, currentFontSize);
        }
    }

    private void applyLineSpacing() {
        TextView[] textViews = {tvAppearance, tvDiet, tvLifestyle, tvReproduction, tvFishingFeatures};
        for (TextView tv : textViews) {
            if (tv != null) tv.setLineSpacing(0, currentLineSpacing);
        }
    }

    private void applyContrast() {
        int alpha = (int) (currentContrast * 255);
        int color = Color.argb(alpha, 255, 255, 255);

        TextView[] textViews = {tvAppearance, tvDiet, tvLifestyle, tvReproduction, tvFishingFeatures};
        for (TextView tv : textViews) {
            if (tv != null) tv.setTextColor(color);
        }
    }

    private void loadFishDetails(String fishName) {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("fish_details").document(fishName)
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful()) {
                        DocumentSnapshot document = task.getResult();
                        if (document != null && document.exists()) {
                            FishDetail details = document.toObject(FishDetail.class);
                            if (details != null) {
                                populateUI(details);
                            }
                        } else {
                            Toast.makeText(this, "Подробная информация не найдена", Toast.LENGTH_SHORT).show();
                        }
                    } else {
                        Log.e(TAG, "Ошибка загрузки деталей: ", task.getException());
                        Toast.makeText(this, "Ошибка загрузки", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void populateUI(FishDetail details) {
        tvAppearance.setText(details.appearanceDesc);
        tvDiet.setText(details.dietDesc);
        tvLifestyle.setText(details.lifestyleDesc);
        tvReproduction.setText(details.reproductionDesc);
        tvFishingFeatures.setText(details.fishingFeaturesDesc);

        if (fishImageName != null && !fishImageName.isEmpty()) {
            int imageResId = getResources().getIdentifier(fishImageName, "drawable", getPackageName());
            if (imageResId != 0) {
                Glide.with(this).load(imageResId).placeholder(R.drawable.ic_fish_placeholder_gray).into(ivFishDetailImage);
            }
        } else {
            ivFishDetailImage.setImageResource(R.drawable.ic_fish_placeholder_gray);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (fontChangeHandler != null) {
            fontChangeHandler.removeCallbacks(increaseFontRunnable);
            fontChangeHandler.removeCallbacks(decreaseFontRunnable);
        }
        if (spacingChangeHandler != null) {
            spacingChangeHandler.removeCallbacks(increaseSpacingRunnable);
            spacingChangeHandler.removeCallbacks(decreaseSpacingRunnable);
        }
        if (contrastChangeHandler != null) {
            contrastChangeHandler.removeCallbacks(increaseContrastRunnable);
            contrastChangeHandler.removeCallbacks(decreaseContrastRunnable);
        }
    }
}