package com.flashden.kursachmobilebd;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MotionEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.drawerlayout.widget.DrawerLayout;

import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class ReelGuideActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private UserDataManager userDataManager;
    private ProgressBar progressBar;
    private NestedScrollView nestedScrollView;

    // Упрощенные переменные для текста
    private TextView tvIntro, tvSpinningReels, tvInertialReels, tvMultiplierReels, tvCharacteristics;

    // Переменные для заголовков (для прокрутки)
    private TextView headerIntro, headerSpinningReels, headerInertialReels, headerMultiplierReels, headerCharacteristics;

    private int currentFontSize = 14;
    private float currentLineSpacing = 1.2f;
    private float currentContrast = 1.0f;

    private Handler fontChangeHandler, spacingChangeHandler, contrastChangeHandler;
    private Runnable increaseFontRunnable, decreaseFontRunnable, increaseSpacingRunnable, decreaseSpacingRunnable, increaseContrastRunnable, decreaseContrastRunnable;
    private PopupWindow settingsPopupWindow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_reel_guide);
        mAuth = FirebaseAuth.getInstance();
        userDataManager = UserDataManager.getInstance();
        db = FirebaseFirestore.getInstance();
        initViews();
        setupToolbar();
        setupNavigationDrawer();
        applyInitialSettings();
        updateNavHeader();
        View root = findViewById(R.id.main_content_reel_guide);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            v.findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);
            return insets;
        });
        loadArticle();
    }

    @Override
    protected void onResume() { super.onResume(); updateNavHeader(); }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawer_layout_reel_guide);
        progressBar = findViewById(R.id.progressBarReelGuide);
        nestedScrollView = findViewById(R.id.nested_scroll_view_reel);

        tvIntro = findViewById(R.id.tv_section_intro);
        tvSpinningReels = findViewById(R.id.tv_section_spinning_reels);
        tvInertialReels = findViewById(R.id.tv_section_inertial_reels);
        tvMultiplierReels = findViewById(R.id.tv_section_multiplier_reels);
        tvCharacteristics = findViewById(R.id.tv_section_characteristics);

        headerIntro = findViewById(R.id.header_intro);
        headerSpinningReels = findViewById(R.id.header_spinning_reels);
        headerInertialReels = findViewById(R.id.header_inertial_reels);
        headerMultiplierReels = findViewById(R.id.header_multiplier_reels);
        headerCharacteristics = findViewById(R.id.header_characteristics);
    }

    private void setupToolbar() {
        findViewById(R.id.btn_menu_reel_guide).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.btn_contents_reel_guide).setOnClickListener(this::showContentsPopup);
        findViewById(R.id.btn_settings_reel_guide).setOnClickListener(this::showCustomPopupWindow);
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_reel_guide);
        Menu menu = navigationView.getMenu();
        menu.setGroupVisible(R.id.group_submenu, true);
        navigationView.setCheckedItem(R.id.nav_sub_reels);
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_literature) {
                boolean isSubmenuVisible = menu.findItem(R.id.nav_sub_fish).isVisible();
                menu.setGroupVisible(R.id.group_submenu, !isSubmenuVisible);
                return true;
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (id == R.id.nav_sub_lines) {
                    Toast.makeText(this, "Раздел в разработке", Toast.LENGTH_SHORT).show();
                    navigationView.setCheckedItem(R.id.nav_sub_reels);
                    return;
                }
                Intent intent = null;
                if (id == R.id.nav_profile) intent = new Intent(this, ProfileActivity.class);
                else if (id == R.id.nav_weather) intent = new Intent(this, MainActivity.class);
                else if (id == R.id.nav_fishing) intent = new Intent(this, FishingForecastActivity.class);
                else if (id == R.id.nav_camera) intent = new Intent(this, SmartCameraActivity.class);
                else if (id == R.id.nav_collection) intent = new Intent(this, CollectionActivity.class);
                else if (id == R.id.nav_maps) intent = new Intent(this, MapActivity.class);
                else if (id == R.id.nav_sub_fish) intent = new Intent(this, FishGuideActivity.class);
                else if (id == R.id.nav_sub_rods) intent = new Intent(this, RodGuideActivity.class);
                else if (id == R.id.nav_sub_lines) intent = new Intent(this, LineGuideActivity.class);
                if (intent != null) {
                    startActivity(intent);
                    finish();
                }
            }, 250);
            return true;
        });
    }

    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_reel_guide);
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);
        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvUserEmail.setText(user.getEmail());
            if (userDataManager != null && !TextUtils.isEmpty(userDataManager.firstName)) tvUsername.setText(userDataManager.firstName);
            else if (userDataManager != null && !TextUtils.isEmpty(userDataManager.username)) tvUsername.setText(userDataManager.username);
            else tvUsername.setText("Загрузка...");
            db.collection("aditional_information_for_user").document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists() && documentSnapshot.contains("profileImageUrl")) {
                            String imageUrl = documentSnapshot.getString("profileImageUrl");
                            if (imageUrl != null && !imageUrl.isEmpty()) Glide.with(this).load(imageUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                            else ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                        } else ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                    });
            headerView.setOnClickListener(v -> {
                startActivity(new Intent(this, ProfileActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });
        } else {
            tvUsername.setText("Гость");
            tvUserEmail.setText("Войдите в аккаунт");
            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
            headerView.setOnClickListener(null);
        }
    }

    private void loadArticle() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("reel_guide_content").document("main_article").get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        ReelGuideArticle article = task.getResult().toObject(ReelGuideArticle.class);
                        if (article != null) populateUI(article);
                    } else Toast.makeText(this, "Ошибка загрузки статьи", Toast.LENGTH_SHORT).show();
                });
    }

    private void populateUI(ReelGuideArticle article) {
        tvIntro.setText(article.sectionIntro);
        tvSpinningReels.setText(article.sectionSpinningReels);
        tvInertialReels.setText(article.sectionInertialReels);
        tvMultiplierReels.setText(article.sectionMultiplierReels);
        tvCharacteristics.setText(article.sectionCharacteristics);
    }

    private void showContentsPopup(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.reel_contents_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.scroll_to_intro) scrollToView(headerIntro);
            else if (id == R.id.scroll_to_spinning) scrollToView(headerSpinningReels);
            else if (id == R.id.scroll_to_inertial) scrollToView(headerInertialReels);
            else if (id == R.id.scroll_to_multiplier) scrollToView(headerMultiplierReels);
            else if (id == R.id.scroll_to_characteristics) scrollToView(headerCharacteristics);
            return true;
        });
        popup.show();
    }

    private void scrollToView(View view) { if (view != null) nestedScrollView.smoothScrollTo(0, view.getTop()); }

    private TextView[] getAllTextViews() {
        return new TextView[]{
                tvIntro, tvSpinningReels, tvInertialReels, tvMultiplierReels, tvCharacteristics
        };
    }

    private void applyInitialSettings() { applyFontSize(); applyLineSpacing(); applyContrast(); }
    private void applyFontSize() { for (TextView tv : getAllTextViews()) if (tv != null) tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, currentFontSize); }
    private void applyLineSpacing() { for (TextView tv : getAllTextViews()) if (tv != null) tv.setLineSpacing(0, currentLineSpacing); }
    private void applyContrast() { int alpha = (int) (currentContrast * 255); int color = Color.argb(alpha, 255, 255, 255); for (TextView tv : getAllTextViews()) if (tv != null) tv.setTextColor(color); }

    @Override
    protected void onPause() {
        super.onPause();
        if (fontChangeHandler != null) fontChangeHandler.removeCallbacksAndMessages(null);
        if (spacingChangeHandler != null) spacingChangeHandler.removeCallbacksAndMessages(null);
        if (contrastChangeHandler != null) contrastChangeHandler.removeCallbacksAndMessages(null);
    }

    // --- Блок настроек (полная копипаста из RodGuideActivity) ---
    private void showCustomPopupWindow(View anchor) { LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE); View popupView = inflater.inflate(R.layout.popup_settings_layout, null); settingsPopupWindow = new PopupWindow(popupView, -2, -2, true); settingsPopupWindow.setElevation(20); popupView.findViewById(R.id.option_font).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showFontControlPopup(anchor); }); popupView.findViewById(R.id.option_spacing).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showSpacingControlPopup(anchor); }); popupView.findViewById(R.id.option_contrast).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showContrastControlPopup(anchor); }); settingsPopupWindow.showAsDropDown(anchor, -16, 0); }
    @SuppressLint("ClickableViewAccessibility") private void showFontControlPopup(View anchor) { View popupView = LayoutInflater.from(this).inflate(R.layout.popup_font_control, null); final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true); popupWindow.setElevation(20); TextView tvDisplay = popupView.findViewById(R.id.tv_font_size_display); Runnable update = () -> tvDisplay.setText("Шрифт: " + currentFontSize); update.run(); fontChangeHandler = new Handler(Looper.getMainLooper()); increaseFontRunnable = () -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); update.run(); fontChangeHandler.postDelayed(increaseFontRunnable, 100); } }; decreaseFontRunnable = () -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); update.run(); fontChangeHandler.postDelayed(decreaseFontRunnable, 100); } }; popupView.findViewById(R.id.btn_increase_font).setOnClickListener(v -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); update.run(); } }); popupView.findViewById(R.id.btn_increase_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(increaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(increaseFontRunnable); return false; }); popupView.findViewById(R.id.btn_decrease_font).setOnClickListener(v -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); update.run(); } }); popupView.findViewById(R.id.btn_decrease_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(decreaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(decreaseFontRunnable); return false; }); popupWindow.showAsDropDown(anchor, -16, 0); }
    @SuppressLint("ClickableViewAccessibility") private void showSpacingControlPopup(View anchor) { View popupView = LayoutInflater.from(this).inflate(R.layout.popup_spacing_control, null); final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true); popupWindow.setElevation(20); TextView tvDisplay = popupView.findViewById(R.id.tv_spacing_display); Runnable update = () -> tvDisplay.setText(String.format(Locale.US, "Интервал: %.1f", currentLineSpacing)); update.run(); spacingChangeHandler = new Handler(Looper.getMainLooper()); increaseSpacingRunnable = () -> { if (currentLineSpacing < 2.0f) { currentLineSpacing = Math.min(2.0f, currentLineSpacing + 0.1f); applyLineSpacing(); update.run(); spacingChangeHandler.postDelayed(increaseSpacingRunnable, 100); } }; decreaseSpacingRunnable = () -> { if (currentLineSpacing > 1.0f) { currentLineSpacing = Math.max(1.0f, currentLineSpacing - 0.1f); applyLineSpacing(); update.run(); spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 100); } }; popupView.findViewById(R.id.btn_increase_spacing).setOnClickListener(v -> { if (currentLineSpacing < 2.0f) { currentLineSpacing = Math.min(2.0f, currentLineSpacing + 0.1f); applyLineSpacing(); update.run(); } }); popupView.findViewById(R.id.btn_increase_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(increaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(increaseSpacingRunnable); return false; }); popupView.findViewById(R.id.btn_decrease_spacing).setOnClickListener(v -> { if (currentLineSpacing > 1.0f) { currentLineSpacing = Math.max(1.0f, currentLineSpacing - 0.1f); applyLineSpacing(); update.run(); } }); popupView.findViewById(R.id.btn_decrease_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(decreaseSpacingRunnable); return false; }); popupWindow.showAsDropDown(anchor, -16, 0); }
    @SuppressLint("ClickableViewAccessibility") private void showContrastControlPopup(View anchor) { View popupView = LayoutInflater.from(this).inflate(R.layout.popup_contrast_control, null); final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true); popupWindow.setElevation(20); TextView tvDisplay = popupView.findViewById(R.id.tv_contrast_display); Runnable update = () -> tvDisplay.setText(String.format(Locale.US, "Контраст: %.2f", currentContrast)); update.run(); contrastChangeHandler = new Handler(Looper.getMainLooper()); increaseContrastRunnable = () -> { if (currentContrast < 1.0f) { currentContrast = Math.min(1.0f, currentContrast + 0.05f); applyContrast(); update.run(); contrastChangeHandler.postDelayed(increaseContrastRunnable, 100); } }; decreaseContrastRunnable = () -> { if (currentContrast > 0.20f) { currentContrast = Math.max(0.20f, currentContrast - 0.05f); applyContrast(); update.run(); contrastChangeHandler.postDelayed(decreaseContrastRunnable, 100); } }; popupView.findViewById(R.id.btn_increase_contrast).setOnClickListener(v -> { if (currentContrast < 1.0f) { currentContrast = Math.min(1.0f, currentContrast + 0.05f); applyContrast(); update.run(); } }); popupView.findViewById(R.id.btn_increase_contrast).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(increaseContrastRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(increaseContrastRunnable); return false; }); popupView.findViewById(R.id.btn_decrease_contrast).setOnClickListener(v -> { if (currentContrast > 0.20f) { currentContrast = Math.max(0.20f, currentContrast - 0.05f); applyContrast(); update.run(); } }); popupView.findViewById(R.id.btn_decrease_contrast).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(decreaseContrastRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(decreaseContrastRunnable); return false; }); popupWindow.showAsDropDown(anchor, -16, 0); }
}