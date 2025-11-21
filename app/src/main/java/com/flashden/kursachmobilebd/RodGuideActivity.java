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
import android.widget.ImageButton;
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

public class RodGuideActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private UserDataManager userDataManager;
    private ProgressBar progressBar;

    private NestedScrollView nestedScrollView;
    private TextView tvIntro, tvAction, tvSpinning, tvFlyFishing, tvFeeder, tvMatch,
            tvPole, tvBolognese, tvCasting, tvBoatIce, tvMaterials, tvHandle, tvGuides, tvReelSeat;
    private TextView headerIntro, headerAction, headerSpinning, headerFlyFishing, headerFeeder, headerMatch,
            headerPole, headerBolognese, headerCasting, headerBoatIce, headerMaterials, headerHandle, headerGuides, headerReelSeat;
    private ImageView ivAction, ivGuides, ivReelSeat;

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
        setContentView(R.layout.activity_rod_guide);

        mAuth = FirebaseAuth.getInstance();
        userDataManager = UserDataManager.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupToolbar();
        setupNavigationDrawer();
        applyInitialSettings();
        updateNavHeader();

        View root = findViewById(R.id.main_content_rod_guide);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            v.findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);
            return insets;
        });

        loadArticle();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
    }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawer_layout_rod_guide);
        progressBar = findViewById(R.id.progressBarRodGuide);
        nestedScrollView = findViewById(R.id.nested_scroll_view_rod);

        tvIntro = findViewById(R.id.tv_section_intro);
        tvAction = findViewById(R.id.tv_section_action);
        tvSpinning = findViewById(R.id.tv_section_spinning);
        tvFlyFishing = findViewById(R.id.tv_section_fly_fishing);
        tvFeeder = findViewById(R.id.tv_section_feeder);
        tvMatch = findViewById(R.id.tv_section_match);
        tvPole = findViewById(R.id.tv_section_pole);
        tvBolognese = findViewById(R.id.tv_section_bolognese);
        tvCasting = findViewById(R.id.tv_section_casting);
        tvBoatIce = findViewById(R.id.tv_section_boat_ice);
        tvMaterials = findViewById(R.id.tv_section_materials);
        tvHandle = findViewById(R.id.tv_section_handle);
        tvGuides = findViewById(R.id.tv_section_guides);
        tvReelSeat = findViewById(R.id.tv_section_reel_seat);

        headerIntro = findViewById(R.id.header_intro);
        headerAction = findViewById(R.id.header_action);
        headerSpinning = findViewById(R.id.header_spinning);
        headerFlyFishing = findViewById(R.id.header_fly_fishing);
        headerFeeder = findViewById(R.id.header_feeder);
        headerMatch = findViewById(R.id.header_match);
        headerPole = findViewById(R.id.header_pole);
        headerBolognese = findViewById(R.id.header_bolognese);
        headerCasting = findViewById(R.id.header_casting);
        headerBoatIce = findViewById(R.id.header_boat_ice);
        headerMaterials = findViewById(R.id.header_materials);
        headerHandle = findViewById(R.id.header_handle);
        headerGuides = findViewById(R.id.header_guides);
        headerReelSeat = findViewById(R.id.header_reel_seat);

        ivAction = findViewById(R.id.iv_image_action);
        ivGuides = findViewById(R.id.iv_image_guides);
        ivReelSeat = findViewById(R.id.iv_image_reel_seat);
    }

    private void setupToolbar() {
        findViewById(R.id.btn_menu_rod_guide).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.btn_contents_rod_guide).setOnClickListener(this::showContentsPopup);
        findViewById(R.id.btn_settings_rod_guide).setOnClickListener(this::showCustomPopupWindow);
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_rod_guide);
        navigationView.getMenu().setGroupVisible(R.id.group_submenu, true);
        navigationView.setCheckedItem(R.id.nav_sub_rods);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_literature) {
                boolean isVisible = navigationView.getMenu().findItem(R.id.nav_sub_fish).isVisible();
                navigationView.getMenu().setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_sub_rods) {
                return true;
            }
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (id == R.id.nav_sub_lines) { // <-- ТОЛЬКО ЭТОТ ПУНКТ В РАЗРАБОТКЕ
                    Toast.makeText(this, "Раздел в разработке", Toast.LENGTH_SHORT).show();
                    navigationView.setCheckedItem(R.id.nav_sub_rods);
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
                else if (id == R.id.nav_sub_reels) intent = new Intent(this, ReelGuideActivity.class); // <-- ТЕПЕРЬ ОН РАБОТАЕТ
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
        NavigationView navigationView = findViewById(R.id.nav_view_rod_guide);
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvUserEmail.setText(user.getEmail());
            if (userDataManager != null && !TextUtils.isEmpty(userDataManager.firstName)) {
                tvUsername.setText(userDataManager.firstName);
            } else if (userDataManager != null && !TextUtils.isEmpty(userDataManager.username)) {
                tvUsername.setText(userDataManager.username);
            } else {
                tvUsername.setText("Загрузка...");
            }
            db.collection("aditional_information_for_user").document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists() && documentSnapshot.contains("profileImageUrl")) {
                            String imageUrl = documentSnapshot.getString("profileImageUrl");
                            if (imageUrl != null && !imageUrl.isEmpty()) {
                                Glide.with(RodGuideActivity.this).load(imageUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                            } else {
                                ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                            }
                        } else {
                            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                        }
                    });
            headerView.setOnClickListener(v -> {
                startActivity(new Intent(RodGuideActivity.this, ProfileActivity.class));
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
        db.collection("rod_guide_content").document("main_article")
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        RodGuideArticle article = task.getResult().toObject(RodGuideArticle.class);
                        if (article != null) {
                            populateUI(article);
                        }
                    } else {
                        Toast.makeText(this, "Ошибка загрузки статьи", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void populateUI(RodGuideArticle article) {
        tvIntro.setText(article.sectionIntro);
        tvAction.setText(article.sectionAction);
        tvSpinning.setText(article.sectionSpinning);
        tvFlyFishing.setText(article.sectionFlyFishing);
        tvFeeder.setText(article.sectionFeeder);
        tvMatch.setText(article.sectionMatch);
        tvPole.setText(article.sectionPole);
        tvBolognese.setText(article.sectionBolognese);
        tvCasting.setText(article.sectionCasting);
        tvBoatIce.setText(article.sectionBoatIce);
        tvMaterials.setText(article.sectionMaterials);
        tvHandle.setText(article.sectionHandle);
        tvGuides.setText(article.sectionGuides);
        tvReelSeat.setText(article.sectionReelSeat);
        loadImage("stroi_ydilisha", ivAction);
        loadImage("propysknie_kolca", ivGuides);
        loadImage("vidy_katushdershatelei", ivReelSeat);
    }

    private void loadImage(String imageName, ImageView imageView) {
        if (imageName != null && !imageName.isEmpty()) {
            int resId = getResources().getIdentifier(imageName, "drawable", getPackageName());
            if (resId != 0) {
                imageView.setImageResource(resId);
                imageView.setVisibility(View.VISIBLE);
            }
        }
    }

    private void showContentsPopup(View v) {
        PopupMenu popup = new PopupMenu(this, v);
        popup.getMenuInflater().inflate(R.menu.rod_contents_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.scroll_to_intro) scrollToView(headerIntro);
            else if (id == R.id.scroll_to_action) scrollToView(headerAction);
            else if (id == R.id.scroll_to_spinning) scrollToView(headerSpinning);
            else if (id == R.id.scroll_to_fly) scrollToView(headerFlyFishing);
            else if (id == R.id.scroll_to_feeder) scrollToView(headerFeeder);
            else if (id == R.id.scroll_to_match) scrollToView(headerMatch);
            else if (id == R.id.scroll_to_pole) scrollToView(headerPole);
            else if (id == R.id.scroll_to_bolognese) scrollToView(headerBolognese);
            else if (id == R.id.scroll_to_casting) scrollToView(headerCasting);
            else if (id == R.id.scroll_to_boat_ice) scrollToView(headerBoatIce);
            else if (id == R.id.scroll_to_materials) scrollToView(headerMaterials);
            else if (id == R.id.scroll_to_handle) scrollToView(headerHandle);
            else if (id == R.id.scroll_to_guides) scrollToView(headerGuides);
            else if (id == R.id.scroll_to_reel_seat) scrollToView(headerReelSeat);
            return true;
        });
        popup.show();
    }

    private void scrollToView(View view) {
        if (view != null && nestedScrollView != null) {
            nestedScrollView.smoothScrollTo(0, view.getTop());
        }
    }

    // --- НАЧАЛО БЛОКА НАСТРОЕК ---
    private void showCustomPopupWindow(View anchor) {
        LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View popupView = inflater.inflate(R.layout.popup_settings_layout, null);
        settingsPopupWindow = new PopupWindow(popupView, -2, -2, true);
        settingsPopupWindow.setElevation(20);
        popupView.findViewById(R.id.option_font).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showFontControlPopup(anchor); });
        popupView.findViewById(R.id.option_spacing).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showSpacingControlPopup(anchor); });
        popupView.findViewById(R.id.option_contrast).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showContrastControlPopup(anchor); });
        settingsPopupWindow.showAsDropDown(anchor, -16, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showFontControlPopup(View anchor) {
        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_font_control, null);
        final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true);
        popupWindow.setElevation(20);
        TextView tvDisplay = popupView.findViewById(R.id.tv_font_size_display);
        Runnable update = () -> tvDisplay.setText("Шрифт: " + currentFontSize);
        update.run();
        fontChangeHandler = new Handler(Looper.getMainLooper());
        increaseFontRunnable = () -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); update.run(); fontChangeHandler.postDelayed(increaseFontRunnable, 100); } };
        decreaseFontRunnable = () -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); update.run(); fontChangeHandler.postDelayed(decreaseFontRunnable, 100); } };
        popupView.findViewById(R.id.btn_increase_font).setOnClickListener(v -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); update.run(); } });
        popupView.findViewById(R.id.btn_increase_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(increaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(increaseFontRunnable); return false; });
        popupView.findViewById(R.id.btn_decrease_font).setOnClickListener(v -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); update.run(); } });
        popupView.findViewById(R.id.btn_decrease_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(decreaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(decreaseFontRunnable); return false; });
        popupWindow.showAsDropDown(anchor, -16, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showSpacingControlPopup(View anchor) {
        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_spacing_control, null);
        final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true);
        popupWindow.setElevation(20);
        TextView tvDisplay = popupView.findViewById(R.id.tv_spacing_display);
        Runnable update = () -> tvDisplay.setText(String.format(Locale.US, "Интервал: %.1f", currentLineSpacing));
        update.run();
        spacingChangeHandler = new Handler(Looper.getMainLooper());
        increaseSpacingRunnable = () -> { if (currentLineSpacing < 2.0f) { currentLineSpacing = Math.min(2.0f, currentLineSpacing + 0.1f); applyLineSpacing(); update.run(); spacingChangeHandler.postDelayed(increaseSpacingRunnable, 100); } };
        decreaseSpacingRunnable = () -> { if (currentLineSpacing > 1.0f) { currentLineSpacing = Math.max(1.0f, currentLineSpacing - 0.1f); applyLineSpacing(); update.run(); spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 100); } };
        popupView.findViewById(R.id.btn_increase_spacing).setOnClickListener(v -> { if (currentLineSpacing < 2.0f) { currentLineSpacing = Math.min(2.0f, currentLineSpacing + 0.1f); applyLineSpacing(); update.run(); } });
        popupView.findViewById(R.id.btn_increase_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(increaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(increaseSpacingRunnable); return false; });
        popupView.findViewById(R.id.btn_decrease_spacing).setOnClickListener(v -> { if (currentLineSpacing > 1.0f) { currentLineSpacing = Math.max(1.0f, currentLineSpacing - 0.1f); applyLineSpacing(); update.run(); } });
        popupView.findViewById(R.id.btn_decrease_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(decreaseSpacingRunnable); return false; });
        popupWindow.showAsDropDown(anchor, -16, 0);
    }

    @SuppressLint("ClickableViewAccessibility")
    private void showContrastControlPopup(View anchor) {
        View popupView = LayoutInflater.from(this).inflate(R.layout.popup_contrast_control, null);
        final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true);
        popupWindow.setElevation(20);
        TextView tvDisplay = popupView.findViewById(R.id.tv_contrast_display);
        Runnable update = () -> tvDisplay.setText(String.format(Locale.US, "Контраст: %.2f", currentContrast));
        update.run();
        contrastChangeHandler = new Handler(Looper.getMainLooper());
        increaseContrastRunnable = () -> { if (currentContrast < MAX_CONTRAST) { currentContrast = Math.min(MAX_CONTRAST, currentContrast + CONTRAST_STEP); applyContrast(); update.run(); contrastChangeHandler.postDelayed(increaseContrastRunnable, 100); } };
        decreaseContrastRunnable = () -> { if (currentContrast > MIN_CONTRAST) { currentContrast = Math.max(MIN_CONTRAST, currentContrast - CONTRAST_STEP); applyContrast(); update.run(); contrastChangeHandler.postDelayed(decreaseContrastRunnable, 100); } };
        popupView.findViewById(R.id.btn_increase_contrast).setOnClickListener(v -> { if (currentContrast < MAX_CONTRAST) { currentContrast = Math.min(MAX_CONTRAST, currentContrast + CONTRAST_STEP); applyContrast(); update.run(); } });
        popupView.findViewById(R.id.btn_increase_contrast).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(increaseContrastRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(increaseContrastRunnable); return false; });
        popupView.findViewById(R.id.btn_decrease_contrast).setOnClickListener(v -> { if (currentContrast > MIN_CONTRAST) { currentContrast = Math.max(MIN_CONTRAST, currentContrast - CONTRAST_STEP); applyContrast(); update.run(); } });
        popupView.findViewById(R.id.btn_decrease_contrast).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(decreaseContrastRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(decreaseContrastRunnable); return false; });
        popupWindow.showAsDropDown(anchor, -16, 0);
    }

    private void applyInitialSettings() {
        applyFontSize();
        applyLineSpacing();
        applyContrast();
    }

    private TextView[] getAllTextViews() {
        return new TextView[]{
                tvIntro, tvAction, tvSpinning, tvFlyFishing, tvFeeder, tvMatch,
                tvPole, tvBolognese, tvCasting, tvBoatIce, tvMaterials, tvHandle, tvGuides, tvReelSeat
        };
    }

    private void applyFontSize() {
        for (TextView tv : getAllTextViews()) {
            if (tv != null) tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, currentFontSize);
        }
    }

    private void applyLineSpacing() {
        for (TextView tv : getAllTextViews()) {
            if (tv != null) tv.setLineSpacing(0, currentLineSpacing);
        }
    }

    private void applyContrast() {
        int alpha = (int) (currentContrast * 255);
        int color = Color.argb(alpha, 255, 255, 255);
        for (TextView tv : getAllTextViews()) {
            if (tv != null) tv.setTextColor(color);
        }
    }
    // --- КОНЕЦ БЛОКА НАСТРОЕК ---

    @Override
    protected void onPause() {
        super.onPause();
        if (fontChangeHandler != null) {
            fontChangeHandler.removeCallbacksAndMessages(null);
        }
        if (spacingChangeHandler != null) {
            spacingChangeHandler.removeCallbacksAndMessages(null);
        }
        if (contrastChangeHandler != null) {
            contrastChangeHandler.removeCallbacksAndMessages(null);
        }
    }
}