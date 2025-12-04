package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.ItemTouchHelper;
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

public class CollectionActivity extends BaseActivity {

    private static final String TAG = "CollectionActivity";

    private DrawerLayout drawerLayout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;

    private RecyclerView rvCatches;
    private CatchAdapter catchAdapter;
    private LinearLayout emptyStateLayout;
    private List<CatchRecord> catchList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_collection);

        View mainContent = findViewById(R.id.main_content_container);
        ViewCompat.setOnApplyWindowInsetsListener(mainContent, (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            int bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;

            v.setPadding(0, topInset, 0, v.getPaddingBottom());

            NavigationView navigationView = findViewById(R.id.nav_view_collection);
            navigationView.setPadding(0, 0, 0, bottomInset);

            return insets;
        });

        drawerLayout = findViewById(R.id.drawer_layout_collection);
        View btnAddCatch = findViewById(R.id.btn_add_collection);

        rvCatches = findViewById(R.id.rvCatches);
        emptyStateLayout = findViewById(R.id.empty_state_layout);
        setupRecyclerView();
        setupSwipeToDelete();

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();

        findViewById(R.id.btn_menu_collection).setOnClickListener(v -> {
            drawerLayout.openDrawer(GravityCompat.START);
        });

        btnAddCatch.setOnClickListener(v -> {
            startActivity(new Intent(this, AddCatchActivity.class));
        });

        setupNavigationDrawer();
    }

    private void setupRecyclerView() {
        rvCatches.setLayoutManager(new LinearLayoutManager(this));
        catchAdapter = new CatchAdapter(this);
        rvCatches.setAdapter(catchAdapter);
        catchAdapter.setOnItemClickListener(catchRecord -> {
            Intent intent = new Intent(CollectionActivity.this, CatchDetailActivity.class);
            intent.putExtra("CATCH_RECORD", catchRecord);
            startActivity(intent);
        });
    }

    private void setupSwipeToDelete() {
        ItemTouchHelper.SimpleCallback simpleCallback = new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder, @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Object item = catchAdapter.getItemAt(position);
                if (item instanceof CatchRecord) {
                    deleteCatchFromFirebase((CatchRecord) item, position);
                } else {
                    catchAdapter.notifyItemChanged(position);
                }
            }

            @Override
            public int getSwipeDirs(@NonNull RecyclerView recyclerView, @NonNull RecyclerView.ViewHolder viewHolder) {
                if (viewHolder.getItemViewType() == CatchAdapter.VIEW_TYPE_HEADER) return 0;
                return super.getSwipeDirs(recyclerView, viewHolder);
            }
        };
        new ItemTouchHelper(simpleCallback).attachToRecyclerView(rvCatches);
    }

    private void deleteCatchFromFirebase(CatchRecord record, int position) {
        if (record.getDocumentId() == null) {
            catchAdapter.notifyItemChanged(position);
            return;
        }
        db.collection("collection_of_caught_fish").document(record.getDocumentId()).delete()
                .addOnSuccessListener(aVoid -> {
                    catchAdapter.removeItem(position);
                    updateUI(catchAdapter.isEmpty());
                    Toast.makeText(this, "Улов удален", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> catchAdapter.notifyItemChanged(position));
    }

    private void loadCatches() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Log.d(TAG, "Пользователь не авторизован. Показываем пустой экран.");
            updateUI(true);
            return;
        }
        String userId = currentUser.getUid();
        Log.d(TAG, "Загрузка улова для пользователя с ID: " + userId);

        db.collection("collection_of_caught_fish")
                .whereEqualTo("Document_ID", userId)
                .orderBy("Date_of_capture", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    Log.d(TAG, "Запрос успешен. Найдено документов: " + queryDocumentSnapshots.size());

                    catchList.clear();
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            CatchRecord record = document.toObject(CatchRecord.class);
                            record.setDocumentId(document.getId());
                            catchList.add(record);
                            Log.d(TAG, "Добавлен улов: " + record.getSpecies() + " от " + record.getDateOfCapture());
                        } catch (Exception e) {
                            Log.e(TAG, "Ошибка преобразования документа в объект: " + document.getId(), e);
                        }
                    }
                    catchAdapter.updateCatches(catchList);
                    updateUI(catchList.isEmpty());
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Ошибка загрузки улова из Firestore", e);
                    updateUI(true);
                });
    }

    private void updateUI(boolean isEmpty) {
        if (isEmpty) {
            rvCatches.setVisibility(View.GONE);
            emptyStateLayout.setVisibility(View.VISIBLE);
        } else {
            rvCatches.setVisibility(View.VISIBLE);
            emptyStateLayout.setVisibility(View.GONE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
        loadCatches();
        MainActivity.attachVideoTo(this);
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_collection);
        navigationView.setCheckedItem(R.id.nav_collection);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            Menu menu = navigationView.getMenu();

            if (id == R.id.nav_literature) {
                boolean isVisible = menu.findItem(R.id.nav_sub_fish).isVisible();
                menu.setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }

            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_collection) return true;

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent intent = null;
                if (id == R.id.nav_profile) {
                    intent = new Intent(this, ProfileActivity.class);
                } else if (id == R.id.nav_weather) {
                    intent = new Intent(this, MainActivity.class);
                } else if (id == R.id.nav_fishing) {
                    intent = new Intent(this, FishingForecastActivity.class);
                } else if (id == R.id.nav_camera) {
                    intent = new Intent(this, SmartCameraActivity.class);
                } else if (id == R.id.nav_maps) {
                    intent = new Intent(this, MapActivity.class);
                } else if (id == R.id.nav_sub_fish) {
                    intent = new Intent(this, FishGuideActivity.class);
                } else if (id == R.id.nav_sub_rods) {
                    intent = new Intent(this, RodGuideActivity.class);
                } else if (id == R.id.nav_sub_reels) {
                    intent = new Intent(this, ReelGuideActivity.class);
                } else if (id == R.id.nav_sub_lines) {
                    intent = new Intent(this, LineGuideActivity.class);
                }

                if (intent != null) {
                    intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(intent);
                }
            }, 250);

            return true;
        });
    }

    // --- ИСПРАВЛЕННЫЙ МЕТОД ---
    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_collection);
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String email = user.getEmail();
            tvUserEmail.setText(email);

            // КЭШ
            String cachedName = userDataManager.getFirstName();
            if (!TextUtils.isEmpty(cachedName)) tvUsername.setText(cachedName);
            else if (!TextUtils.isEmpty(userDataManager.getUsername())) tvUsername.setText(userDataManager.getUsername());
            else tvUsername.setText("Пользователь");

            String cachedPhoto = userDataManager.getProfileImageUrl();
            if (!TextUtils.isEmpty(cachedPhoto)) Glide.with(this).load(cachedPhoto).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);

            // ЗАГРУЗКА ИЗ СЕТИ
            db.collection("aditional_information_for_user").document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            if (documentSnapshot.contains("profileImageUrl")) {
                                String imageUrl = documentSnapshot.getString("profileImageUrl");
                                if (!TextUtils.isEmpty(imageUrl)) {
                                    userDataManager.setProfileImageUrl(imageUrl);
                                    Glide.with(this).load(imageUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                                }
                            }
                            String fName = documentSnapshot.getString("firstName");
                            if (!TextUtils.isEmpty(fName) && !fName.equals("Nil")) {
                                userDataManager.setFirstName(fName);
                                tvUsername.setText(fName);
                            }
                        }
                    });

            db.collection("Users").document(user.getUid()).get().addOnSuccessListener(snap -> {
                if(snap.exists()){
                    String username = snap.getString("username");
                    userDataManager.setUsername(username);
                    if(tvUsername.getText().toString().equals("Пользователь")) tvUsername.setText(username);
                }
            });

            ivProfilePic.setOnClickListener(v -> {
                startActivity(new Intent(CollectionActivity.this, ProfileActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });
        } else {
            tvUsername.setText("Гость");
            tvUserEmail.setText("Войдите в аккаунт");
            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
        }
    }
}