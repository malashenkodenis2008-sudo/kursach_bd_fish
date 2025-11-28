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

public class LineGuideActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private FirebaseFirestore db;
    private FirebaseAuth mAuth;
    private UserDataManager userDataManager;
    private ProgressBar progressBar;
    private NestedScrollView nestedScrollView;

    private TextView tvIntro, tvMono, tvCopolymer, tvHighPolymer, tvFluoro, tvBraid, tvColor, tvStrength, tvGravity;
    private TextView headerIntro, headerMono, headerCopolymer, headerHighPolymer, headerFluoro, headerBraid, headerColor, headerStrength, headerGravity;

    private ImageView ivBraid, ivColor, ivStrength;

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
        setContentView(R.layout.activity_line_guide);

        mAuth = FirebaseAuth.getInstance();
        userDataManager = UserDataManager.getInstance();
        db = FirebaseFirestore.getInstance();

        initViews();
        setupToolbar();
        setupNavigationDrawer();
        applyInitialSettings();
        updateNavHeader();

        View root = findViewById(R.id.main_content_line_guide);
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
        drawerLayout = findViewById(R.id.drawer_layout_line_guide);
        progressBar = findViewById(R.id.progressBarLineGuide);
        nestedScrollView = findViewById(R.id.nested_scroll_view_line);

        tvIntro = findViewById(R.id.tv_section_intro);
        tvMono = findViewById(R.id.tv_section_mono);
        tvCopolymer = findViewById(R.id.tv_section_copolymer);
        tvHighPolymer = findViewById(R.id.tv_section_high_polymer);
        tvFluoro = findViewById(R.id.tv_section_fluoro);
        tvBraid = findViewById(R.id.tv_section_braid);
        tvColor = findViewById(R.id.tv_section_color);
        tvStrength = findViewById(R.id.tv_section_strength);
        tvGravity = findViewById(R.id.tv_section_gravity);

        headerIntro = findViewById(R.id.header_intro);
        headerMono = findViewById(R.id.header_mono);
        headerCopolymer = findViewById(R.id.header_copolymer);
        headerHighPolymer = findViewById(R.id.header_high_polymer);
        headerFluoro = findViewById(R.id.header_fluoro);
        headerBraid = findViewById(R.id.header_braid);
        headerColor = findViewById(R.id.header_color);
        headerStrength = findViewById(R.id.header_strength);
        headerGravity = findViewById(R.id.header_gravity);

        ivBraid = findViewById(R.id.iv_braid_image);
        ivColor = findViewById(R.id.iv_color_image);
        ivStrength = findViewById(R.id.iv_strength_image);
    }

    private void setupToolbar() {
        findViewById(R.id.btn_menu_line_guide).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        findViewById(R.id.btn_contents_line_guide).setOnClickListener(this::showContentsPopup);
        findViewById(R.id.btn_settings_line_guide).setOnClickListener(this::showCustomPopupWindow);
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_line_guide);
        Menu menu = navigationView.getMenu();
        menu.setGroupVisible(R.id.group_submenu, true);
        navigationView.setCheckedItem(R.id.nav_sub_lines);
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_literature) {
                boolean isSubmenuVisible = menu.findItem(R.id.nav_sub_fish).isVisible();
                menu.setGroupVisible(R.id.group_submenu, !isSubmenuVisible);
                return true;
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_sub_lines) return true;
            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent intent = null;
                if (id == R.id.nav_profile) intent = new Intent(this, ProfileActivity.class);
                else if (id == R.id.nav_weather) intent = new Intent(this, MainActivity.class);
                else if (id == R.id.nav_fishing) intent = new Intent(this, FishingForecastActivity.class);
                else if (id == R.id.nav_camera) intent = new Intent(this, SmartCameraActivity.class);
                else if (id == R.id.nav_collection) intent = new Intent(this, CollectionActivity.class);
                else if (id == R.id.nav_maps) intent = new Intent(this, MapActivity.class);
                else if (id == R.id.nav_sub_fish) intent = new Intent(this, FishGuideActivity.class);
                else if (id == R.id.nav_sub_rods) intent = new Intent(this, RodGuideActivity.class);
                else if (id == R.id.nav_sub_reels) intent = new Intent(this, ReelGuideActivity.class);

                if (intent != null) {
                    startActivity(intent);
                    finish();
                }
            }, 250);
            return true;
        });
    }

    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_line_guide);
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvUserEmail.setText(user.getEmail());

            db.collection("aditional_information_for_user").document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists() && documentSnapshot.contains("profileImageUrl")) {
                            String imageUrl = documentSnapshot.getString("profileImageUrl");
                            if (imageUrl != null && !imageUrl.isEmpty()) {
                                Glide.with(this).load(imageUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                            } else {
                                ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                            }
                        } else {
                            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
                        }
                    });

            ivProfilePic.setOnClickListener(v -> {
                startActivity(new Intent(LineGuideActivity.this, ProfileActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });

            if (!TextUtils.isEmpty(userDataManager.firstName)) {
                tvUsername.setText(userDataManager.firstName);
            } else if (!TextUtils.isEmpty(userDataManager.username)) {
                tvUsername.setText(userDataManager.username);
            } else {
                tvUsername.setText("Загрузка...");
                db.collection("Users").document(user.getUid()).get().addOnSuccessListener(userDoc -> {
                    if (userDoc.exists()) {
                        userDataManager.username = userDoc.getString("username");
                    }
                    db.collection("aditional_information_for_user").document(user.getUid()).get().addOnSuccessListener(additionalInfoDoc -> {
                        if (additionalInfoDoc.exists()) {
                            userDataManager.firstName = additionalInfoDoc.getString("firstName");
                        }
                        if (!TextUtils.isEmpty(userDataManager.firstName)) {
                            tvUsername.setText(userDataManager.firstName);
                        } else if (!TextUtils.isEmpty(userDataManager.username)) {
                            tvUsername.setText(userDataManager.username);
                        } else {
                            tvUsername.setText("Имя не указано");
                        }
                    });
                });
            }
        } else {
            tvUsername.setText("Гость");
            tvUserEmail.setText("Войдите в аккаунт");
            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
            ivProfilePic.setOnClickListener(v -> {
                startActivity(new Intent(LineGuideActivity.this, LoginActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });
        }
    }

    private void loadArticle() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection("line_guide_content").document("main_article").get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null && task.getResult().exists()) {
                        LineGuideArticle article = task.getResult().toObject(LineGuideArticle.class);
                        if (article != null) populateUI(article);
                    } else Toast.makeText(this, "Ошибка загрузки статьи", Toast.LENGTH_SHORT).show();
                });
    }

    private void populateUI(LineGuideArticle article) {
        tvIntro.setText(article.sectionIntro);
        tvMono.setText(article.sectionMono);
        tvCopolymer.setText(article.sectionCopolymer);
        tvHighPolymer.setText(article.sectionHighPolymer);
        tvFluoro.setText(article.sectionFluoro);
        tvBraid.setText(article.sectionBraid);
        tvColor.setText(article.sectionColor);
        tvStrength.setText(article.sectionStrength);
        tvGravity.setText(article.sectionGravity);


        loadImage("pletennaya_leska", ivBraid);
        loadImage("o_cvete_leski", ivColor);
        loadImage("procnost_leski", ivStrength);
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
        popup.getMenuInflater().inflate(R.menu.line_contents_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.scroll_to_intro) scrollToView(headerIntro);
            else if (id == R.id.scroll_to_mono) scrollToView(headerMono);
            else if (id == R.id.scroll_to_copolymer) scrollToView(headerCopolymer);
            else if (id == R.id.scroll_to_high_polymer) scrollToView(headerHighPolymer);
            else if (id == R.id.scroll_to_fluoro) scrollToView(headerFluoro);
            else if (id == R.id.scroll_to_braid) scrollToView(headerBraid);
            else if (id == R.id.scroll_to_color) scrollToView(headerColor);
            else if (id == R.id.scroll_to_strength) scrollToView(headerStrength);
            else if (id == R.id.scroll_to_gravity) scrollToView(headerGravity);
            return true;
        });
        popup.show();
    }

    private void scrollToView(View view) { if (view != null) nestedScrollView.smoothScrollTo(0, view.getTop()); }

    private TextView[] getAllTextViews() {
        return new TextView[]{
                tvIntro, tvMono, tvCopolymer, tvHighPolymer, tvFluoro, tvBraid, tvColor, tvStrength, tvGravity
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

    private void showCustomPopupWindow(View anchor) { LayoutInflater inflater = (LayoutInflater) getSystemService(Context.LAYOUT_INFLATER_SERVICE); View popupView = inflater.inflate(R.layout.popup_settings_layout, null); settingsPopupWindow = new PopupWindow(popupView, -2, -2, true); settingsPopupWindow.setElevation(20); popupView.findViewById(R.id.option_font).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showFontControlPopup(anchor); }); popupView.findViewById(R.id.option_spacing).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showSpacingControlPopup(anchor); }); popupView.findViewById(R.id.option_contrast).setOnClickListener(v -> { settingsPopupWindow.dismiss(); showContrastControlPopup(anchor); }); settingsPopupWindow.showAsDropDown(anchor, -16, 0); }
    @SuppressLint("ClickableViewAccessibility") private void showFontControlPopup(View anchor) { View popupView = LayoutInflater.from(this).inflate(R.layout.popup_font_control, null); final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true); popupWindow.setElevation(20); TextView tvDisplay = popupView.findViewById(R.id.tv_font_size_display); Runnable update = () -> tvDisplay.setText("Шрифт: " + currentFontSize); update.run(); fontChangeHandler = new Handler(Looper.getMainLooper()); increaseFontRunnable = () -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); update.run(); fontChangeHandler.postDelayed(increaseFontRunnable, 100); } }; decreaseFontRunnable = () -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); update.run(); fontChangeHandler.postDelayed(decreaseFontRunnable, 100); } }; popupView.findViewById(R.id.btn_increase_font).setOnClickListener(v -> { if (currentFontSize < 44) { currentFontSize++; applyFontSize(); update.run(); } }); popupView.findViewById(R.id.btn_increase_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(increaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(increaseFontRunnable); return false; }); popupView.findViewById(R.id.btn_decrease_font).setOnClickListener(v -> { if (currentFontSize > 8) { currentFontSize--; applyFontSize(); update.run(); } }); popupView.findViewById(R.id.btn_decrease_font).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) fontChangeHandler.postDelayed(decreaseFontRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) fontChangeHandler.removeCallbacks(decreaseFontRunnable); return false; }); popupWindow.showAsDropDown(anchor, -16, 0); }
    @SuppressLint("ClickableViewAccessibility") private void showSpacingControlPopup(View anchor) { View popupView = LayoutInflater.from(this).inflate(R.layout.popup_spacing_control, null); final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true); popupWindow.setElevation(20); TextView tvDisplay = popupView.findViewById(R.id.tv_spacing_display); Runnable update = () -> tvDisplay.setText(String.format(Locale.US, "Интервал: %.1f", currentLineSpacing)); update.run(); spacingChangeHandler = new Handler(Looper.getMainLooper()); increaseSpacingRunnable = () -> { if (currentLineSpacing < 2.0f) { currentLineSpacing = Math.min(2.0f, currentLineSpacing + 0.1f); applyLineSpacing(); update.run(); spacingChangeHandler.postDelayed(increaseSpacingRunnable, 100); } }; decreaseSpacingRunnable = () -> { if (currentLineSpacing > 1.0f) { currentLineSpacing = Math.max(1.0f, currentLineSpacing - 0.1f); applyLineSpacing(); update.run(); spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 100); } }; popupView.findViewById(R.id.btn_increase_spacing).setOnClickListener(v -> { if (currentLineSpacing < 2.0f) { currentLineSpacing = Math.min(2.0f, currentLineSpacing + 0.1f); applyLineSpacing(); update.run(); } }); popupView.findViewById(R.id.btn_increase_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(increaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(increaseSpacingRunnable); return false; }); popupView.findViewById(R.id.btn_decrease_spacing).setOnClickListener(v -> { if (currentLineSpacing > 1.0f) { currentLineSpacing = Math.max(1.0f, currentLineSpacing - 0.1f); applyLineSpacing(); update.run(); } }); popupView.findViewById(R.id.btn_decrease_spacing).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) spacingChangeHandler.postDelayed(decreaseSpacingRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) spacingChangeHandler.removeCallbacks(decreaseSpacingRunnable); return false; }); popupWindow.showAsDropDown(anchor, -16, 0); }
    @SuppressLint("ClickableViewAccessibility") private void showContrastControlPopup(View anchor) { View popupView = LayoutInflater.from(this).inflate(R.layout.popup_contrast_control, null); final PopupWindow popupWindow = new PopupWindow(popupView, -2, -2, true); popupWindow.setElevation(20); TextView tvDisplay = popupView.findViewById(R.id.tv_contrast_display); Runnable update = () -> tvDisplay.setText(String.format(Locale.US, "Контраст: %.2f", currentContrast)); update.run(); contrastChangeHandler = new Handler(Looper.getMainLooper()); increaseContrastRunnable = () -> { if (currentContrast < 1.0f) { currentContrast = Math.min(1.0f, currentContrast + 0.05f); applyContrast(); update.run(); contrastChangeHandler.postDelayed(increaseContrastRunnable, 100); } }; decreaseContrastRunnable = () -> { if (currentContrast > 0.20f) { currentContrast = Math.max(0.20f, currentContrast - 0.05f); applyContrast(); update.run(); contrastChangeHandler.postDelayed(decreaseContrastRunnable, 100); } }; popupView.findViewById(R.id.btn_increase_contrast).setOnClickListener(v -> { if (currentContrast < 1.0f) { currentContrast = Math.min(1.0f, currentContrast + 0.05f); applyContrast(); update.run(); } }); popupView.findViewById(R.id.btn_increase_contrast).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(increaseContrastRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(increaseContrastRunnable); return false; }); popupView.findViewById(R.id.btn_decrease_contrast).setOnClickListener(v -> { if (currentContrast > 0.20f) { currentContrast = Math.max(0.20f, currentContrast - 0.05f); applyContrast(); update.run(); } }); popupView.findViewById(R.id.btn_decrease_contrast).setOnTouchListener((v, event) -> { if (event.getAction() == MotionEvent.ACTION_DOWN) contrastChangeHandler.postDelayed(decreaseContrastRunnable, 500); if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) contrastChangeHandler.removeCallbacks(decreaseContrastRunnable); return false; }); popupWindow.showAsDropDown(anchor, -16, 0); }
}