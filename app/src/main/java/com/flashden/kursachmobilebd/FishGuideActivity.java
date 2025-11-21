package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class FishGuideActivity extends AppCompatActivity {

    private static final String TAG = "FishGuideActivity";

    private DrawerLayout drawerLayout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;
    private boolean isSubmenuVisible = false;

    private FishGuideAdapter adapter;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_fish_guide);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();

        progressBar = findViewById(R.id.progressBar);

        View root = findViewById(R.id.main_content_fish_guide);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            v.findViewById(R.id.appBarLayout).setPadding(0, topInset, 0, 0);
            v.findViewById(R.id.rvFishGuide).setPadding(0, 0, 0, bottomInset);
            return insets;
        });

        drawerLayout = findViewById(R.id.drawer_layout_fish_guide);
        findViewById(R.id.btn_menu_fish_guide).setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        // ОБРАБОТЧИК КЛИКА ДЛЯ КНОПКИ НАСТРОЕК УДАЛЕН

        setupRecyclerView();
        setupNavigationDrawer();

        loadFishDataFromFirebase();
    }

    private void setupRecyclerView() {
        RecyclerView rvFishGuide = findViewById(R.id.rvFishGuide);
        rvFishGuide.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FishGuideAdapter(this);
        rvFishGuide.setAdapter(adapter);
    }

    private void loadFishDataFromFirebase() {
        progressBar.setVisibility(View.VISIBLE);

        db.collection("fish_info")
                .orderBy("common_name", Query.Direction.ASCENDING)
                .get()
                .addOnCompleteListener(task -> {
                    progressBar.setVisibility(View.GONE);
                    if (task.isSuccessful() && task.getResult() != null) {
                        List<FishInfo> fishList = new ArrayList<>();
                        for (QueryDocumentSnapshot document : task.getResult()) {
                            FishInfo fish = document.toObject(FishInfo.class);
                            fishList.add(fish);
                        }
                        adapter.updateData(fishList);
                    } else {
                        Log.w(TAG, "Ошибка загрузки данных о рыбах.", task.getException());
                        Toast.makeText(FishGuideActivity.this, "Не удалось загрузить справочник.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_fish_guide);
        navigationView.getMenu().setGroupVisible(R.id.group_submenu, true);
        navigationView.setCheckedItem(R.id.nav_sub_fish);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_literature) {
                boolean isVisible = navigationView.getMenu().findItem(R.id.nav_sub_fish).isVisible();
                navigationView.getMenu().setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_sub_fish) {
                return true;
            }
            new Handler(Looper.getMainLooper()).postDelayed(() -> {

                Intent intent = null;
                if (id == R.id.nav_profile) intent = new Intent(this, ProfileActivity.class);
                else if (id == R.id.nav_weather) intent = new Intent(this, MainActivity.class);
                else if (id == R.id.nav_fishing) intent = new Intent(this, FishingForecastActivity.class);
                else if (id == R.id.nav_camera) intent = new Intent(this, SmartCameraActivity.class);
                else if (id == R.id.nav_collection) intent = new Intent(this, CollectionActivity.class);
                else if (id == R.id.nav_maps) intent = new Intent(this, MapActivity.class);
                else if (id == R.id.nav_sub_rods) intent = new Intent(this, RodGuideActivity.class);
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
        NavigationView navigationView = findViewById(R.id.nav_view_fish_guide);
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
                startActivity(new Intent(FishGuideActivity.this, ProfileActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });

            if (!TextUtils.isEmpty(userDataManager.firstName)) {
                tvUsername.setText(userDataManager.firstName);
            } else if (!TextUtils.isEmpty(userDataManager.username)) {
                tvUsername.setText(userDataManager.username);
            } else {
                // ... (код загрузки имени, если его нет)
            }
        } else {
            tvUsername.setText("Гость");
            tvUserEmail.setText("Войдите в аккаунт");
            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
        }
    }
}