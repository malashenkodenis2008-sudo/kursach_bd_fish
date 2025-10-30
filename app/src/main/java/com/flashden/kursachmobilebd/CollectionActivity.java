package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class CollectionActivity extends AppCompatActivity {

    private DrawerLayout drawerLayout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_collection);

        drawerLayout = findViewById(R.id.drawer_layout_collection);
        View btnAddCatch = findViewById(R.id.btn_add_collection);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();

        findViewById(R.id.btn_menu_collection).setOnClickListener(v -> {
            drawerLayout.openDrawer(GravityCompat.START);
        });

        // =======================================================
        //     ИЗМЕНЕНИЕ: Открываем новую активность AddCatchActivity
        // =======================================================
        btnAddCatch.setOnClickListener(v -> {
            startActivity(new Intent(this, AddCatchActivity.class));
        });
        // =======================================================

        setupNavigationDrawer();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_collection);
        navigationView.setCheckedItem(R.id.nav_collection);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
            } else if (id == R.id.nav_weather) {
                finish();
            } else if (id == R.id.nav_fishing) {
                startActivity(new Intent(this, FishingForecastActivity.class));
            } else if (id == R.id.nav_camera) {
                startActivity(new Intent(this, SmartCameraActivity.class));
            } else if (id == R.id.nav_collection) {
                // Ничего не делаем
            }
            drawerLayout.closeDrawer(GravityCompat.START);
            return true;
        });
    }

    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_collection);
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
                startActivity(new Intent(CollectionActivity.this, ProfileActivity.class));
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
        }
    }
}