package com.flashden.kursachmobilebd;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MapActivity extends AppCompatActivity implements OnMapReadyCallback,
        GoogleMap.OnMapLongClickListener, AddMarkerBottomSheet.OnMarkerSaveListener,
        GoogleMap.OnMarkerClickListener, MarkerListBottomSheet.OnMarkerAction {

    private static final String TAG = "MapActivity";
    // Коллекция с доп инфой (Имя, Фамилия)
    private static final String COLLECTION_INFO = "aditional_information_for_user";
    // Коллекция с основными данными (Никнейм)
    private static final String COLLECTION_USERS = "Users";

    private final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private DrawerLayout drawerLayout;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;
    private Marker searchMarker;
    private List<Marker> customMarkers = new ArrayList<>();

    private final ActivityResultLauncher<Intent> mapSearchLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    LatLng selectedPlaceLatLng = result.getData().getParcelableExtra("place_latlng");
                    if (selectedPlaceLatLng != null && mMap != null) {
                        if (searchMarker != null) searchMarker.remove();
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(selectedPlaceLatLng, 14f), 2000, null);
                        searchMarker = mMap.addMarker(new MarkerOptions().position(selectedPlaceLatLng));
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        setContentView(R.layout.activity_map);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();

        drawerLayout = findViewById(R.id.drawer_layout_map);
        ImageButton btnMenu = findViewById(R.id.btn_menu_map);
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        findViewById(R.id.search_bar_card).setOnClickListener(v -> {
            Intent intent = new Intent(MapActivity.this, MapSearchActivity.class);
            mapSearchLauncher.launch(intent);
        });

        ImageButton btnMarkerList = findViewById(R.id.btn_marker_list);
        btnMarkerList.setOnClickListener(v -> showMarkerList());

        setupCustomMapButtons();
        setupNavigationDrawer();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map_fragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.map_root), (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            View searchBar = findViewById(R.id.search_bar_card);
            if(searchBar != null){
                android.widget.RelativeLayout.LayoutParams params = (android.widget.RelativeLayout.LayoutParams) searchBar.getLayoutParams();
                params.topMargin = topInset + (int) (16 * getResources().getDisplayMetrics().density);
                searchBar.setLayoutParams(params);
            }
            return insets;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader(); // Принудительно обновляем шапку
        MainActivity.attachVideoTo(this);
    }

    // ================================================================
    //      ИСПРАВЛЕННЫЙ МЕТОД ИМПОРТА ИМЕНИ (updateNavHeader)
    // ================================================================
    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_map);
        if (navigationView == null) return;

        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            // 1. Ставим Email
            String email = user.getEmail();
            tvUserEmail.setText(email);

            // 2. Пробуем кэш
            String cachedName = userDataManager.getFirstName();
            String cachedUsername = userDataManager.getUsername();
            String cachedPhoto = userDataManager.getProfileImageUrl();

            // Ставим фото
            if (!TextUtils.isEmpty(cachedPhoto)) {
                Glide.with(this).load(cachedPhoto).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
            }

            // Ставим имя из кэша пока грузится сеть
            if (!TextUtils.isEmpty(cachedName)) {
                tvUsername.setText(cachedName);
            } else if (!TextUtils.isEmpty(cachedUsername)) {
                tvUsername.setText(cachedUsername);
            } else {
                tvUsername.setText("Загрузка...");
            }

            // --- ЗАГРУЗКА ИЗ FIREBASE (ПРИНУДИТЕЛЬНАЯ) ---

            // ШАГ А: Сначала грузим USERNAME из коллекции Users
            db.collection(COLLECTION_USERS).document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String username = documentSnapshot.getString("username");
                            if (username != null && !username.isEmpty()) {
                                userDataManager.setUsername(username); // Сохраняем
                                // Если в шапке сейчас "Загрузка..." или пусто, ставим Username
                                if (tvUsername.getText().toString().equals("Загрузка...") || tvUsername.getText().toString().isEmpty()) {
                                    tvUsername.setText(username);
                                }
                            }
                        }

                        // ШАГ Б: Грузим ИМЯ (FirstName) из коллекции профиля (оно приоритетнее)
                        db.collection(COLLECTION_INFO).document(user.getUid()).get()
                                .addOnSuccessListener(infoSnap -> {
                                    if (infoSnap.exists()) {
                                        // Фото
                                        String photoUrl = infoSnap.getString("profileImageUrl");
                                        if (photoUrl != null && !photoUrl.isEmpty()) {
                                            userDataManager.setProfileImageUrl(photoUrl);
                                            Glide.with(this).load(photoUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                                        }

                                        // Имя (FirstName)
                                        String firstName = infoSnap.getString("firstName");
                                        if (firstName != null && !firstName.isEmpty() && !firstName.equals("Nil")) {
                                            userDataManager.setFirstName(firstName);
                                            tvUsername.setText(firstName); // Переписываем Username на Имя
                                        }
                                    }
                                });
                    });

            ivProfilePic.setOnClickListener(v -> {
                startActivity(new Intent(this, ProfileActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });

        } else {
            tvUsername.setText("Гость");
            tvUserEmail.setText("Войдите в аккаунт");
        }
    }
    // ================================================================


    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_map);
        if (navigationView == null) return;

        navigationView.setCheckedItem(R.id.nav_maps);
        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            Menu menu = navigationView.getMenu();

            if (id == R.id.nav_literature) {
                boolean isVisible = menu.findItem(R.id.nav_sub_fish).isVisible();
                menu.setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }

            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_maps) return true;

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                Intent intent = null;
                if (id == R.id.nav_profile) intent = new Intent(this, ProfileActivity.class);
                else if (id == R.id.nav_weather) intent = new Intent(this, MainActivity.class);
                else if (id == R.id.nav_fishing) intent = new Intent(this, FishingForecastActivity.class);
                else if (id == R.id.nav_camera) intent = new Intent(this, SmartCameraActivity.class);
                else if (id == R.id.nav_collection) intent = new Intent(this, CollectionActivity.class);
                else if (id == R.id.nav_sub_fish) intent = new Intent(this, FishGuideActivity.class);
                else if (id == R.id.nav_sub_rods) intent = new Intent(this, RodGuideActivity.class);
                else if (id == R.id.nav_sub_reels) intent = new Intent(this, ReelGuideActivity.class);
                else if (id == R.id.nav_sub_lines) intent = new Intent(this, LineGuideActivity.class);

                if (intent != null) {
                    intent.setFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                    startActivity(intent);
                }
            }, 250);
            return true;
        });
    }

    private void loadMarkersFromFirebase() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null || mMap == null) return;

        db.collection("geo_maps").whereEqualTo("Document_ID", currentUser.getUid()).get().addOnSuccessListener(queryDocumentSnapshots -> {
            for (Marker marker : customMarkers) marker.remove();
            customMarkers.clear();

            for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                try {
                    String docId = document.getId();
                    Double lat = document.getDouble("Width");
                    Double lng = document.getDouble("Longitude");
                    String title = document.getString("Point_name");
                    String snippet = document.getString("Description");
                    String type = document.getString("Type");
                    Date date = document.getDate("creationDate");

                    if (lat != null && lng != null) {
                        LatLng position = new LatLng(lat, lng);
                        int iconResId = getIconResourceForType(type);
                        CustomMarkerData markerData = new CustomMarkerData(position, title, snippet, iconResId, type, docId, date);

                        BitmapDescriptor customIcon = createCustomMarkerBitmap(this, markerData);

                        MarkerOptions markerOptions = new MarkerOptions()
                                .position(position)
                                .title(title)
                                .snippet(snippet)
                                .icon(customIcon)
                                .anchor(0.5f, 1.0f);

                        Marker newMarker = mMap.addMarker(markerOptions);
                        if (newMarker != null) {
                            newMarker.setTag(markerData);
                            customMarkers.add(newMarker);
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Ошибка парсинга метки", e);
                }
            }
        });
    }

    private BitmapDescriptor createCustomMarkerBitmap(Context context, CustomMarkerData markerData) {
        View markerView = LayoutInflater.from(context).inflate(R.layout.custom_marker_layout, null);
        TextView markerText = markerView.findViewById(R.id.marker_text);
        ImageView markerIcon = markerView.findViewById(R.id.marker_icon);
        markerText.setText(markerData.getTitle());
        markerIcon.setImageResource(markerData.getIconResId());
        markerView.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        markerView.layout(0, 0, markerView.getMeasuredWidth(), markerView.getMeasuredHeight());
        Bitmap bitmap = Bitmap.createBitmap(markerView.getMeasuredWidth(), markerView.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        markerView.draw(canvas);
        return BitmapDescriptorFactory.fromBitmap(bitmap);
    }

    private int getIconResourceForType(String type) {
        switch (type) {
            case "Рыба": return R.drawable.ic_marker_fish;
            case "Поплавок": return R.drawable.ic_marker_float;
            case "Крючок": return R.drawable.ic_marker_hook;
            case "Лунка": return R.drawable.ic_marker_ice_hole;
            case "Трава": return R.drawable.ic_marker_grass;
            case "Камни": return R.drawable.ic_marker_stones;
            case "Внимание": return R.drawable.ic_marker_warning;
            case "Фарватер": return R.drawable.ic_marker_fairway;
            case "Причал": return R.drawable.ic_marker_pier;
            case "Лагерь": return R.drawable.ic_marker_camp;
            case "Грибы": return R.drawable.ic_marker_mushrooms;
            case "Точки": return R.drawable.ic_marker_points;
            default: return R.drawable.ic_location_marker;
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setMyLocationButtonEnabled(false);
        mMap.setOnMapLongClickListener(this);
        mMap.setOnMarkerClickListener(this);

        enableMyLocation();
        loadMarkersFromFirebase();
    }

    @Override
    public void onMapLongClick(@NonNull LatLng latLng) {
        AddMarkerBottomSheet bottomSheet = AddMarkerBottomSheet.newInstance(latLng);
        bottomSheet.show(getSupportFragmentManager(), "AddMarkerBottomSheet");
    }

    @Override
    public void onMarkerSave(CustomMarkerData markerData) {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Для сохранения войдите в аккаунт", Toast.LENGTH_SHORT).show();
            return;
        }

        if (markerData.getDocumentId() != null) {
            // Здесь должна быть логика обновления
        } else {
            saveNewMarkerToFirebase(markerData, currentUser.getUid());
        }
    }

    private void saveNewMarkerToFirebase(CustomMarkerData markerData, String userId) {
        DocumentReference ref = db.collection("geo_maps").document();
        Map<String, Object> data = new HashMap<>();
        data.put("Document_ID", userId);
        data.put("Point_name", markerData.getTitle());
        data.put("Description", markerData.getSnippet());
        data.put("Width", markerData.getPosition().latitude);
        data.put("Longitude", markerData.getPosition().longitude);
        data.put("Type", markerData.getIconType());
        data.put("creationDate", FieldValue.serverTimestamp());

        ref.set(data).addOnSuccessListener(aVoid -> {
            loadMarkersFromFirebase();
            Toast.makeText(this, "Метка добавлена", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public boolean onMarkerClick(@NonNull Marker marker) {
        if (marker.getTag() instanceof CustomMarkerData) {
            CustomMarkerData data = (CustomMarkerData) marker.getTag();
            showMarkerDetailsDialog(data);
            return true;
        }
        return false;
    }

    private void showMarkerDetailsDialog(CustomMarkerData data) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_marker_details, null);
        builder.setView(dialogView);

        TextView tvTitle = dialogView.findViewById(R.id.tv_marker_title);
        TextView tvDate = dialogView.findViewById(R.id.tv_marker_date);
        TextView tvLat = dialogView.findViewById(R.id.tv_marker_lat);
        TextView tvLng = dialogView.findViewById(R.id.tv_marker_lng);
        TextView tvDistance = dialogView.findViewById(R.id.tv_marker_distance);
        TextView tvComment = dialogView.findViewById(R.id.tv_marker_comment);
        View layoutComment = dialogView.findViewById(R.id.layout_comment);

        tvTitle.setText(data.getTitle());
        tvLat.setText(String.format(Locale.getDefault(), "%.6f", data.getPosition().latitude));
        tvLng.setText(String.format(Locale.getDefault(), "%.6f", data.getPosition().longitude));

        if (data.getCreationDate() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yy - HH:mm", Locale.getDefault());
            tvDate.setText(sdf.format(data.getCreationDate()));
        } else {
            tvDate.setText("Неизвестно");
        }

        if (TextUtils.isEmpty(data.getSnippet())) {
            layoutComment.setVisibility(View.GONE);
        } else {
            layoutComment.setVisibility(View.VISIBLE);
            tvComment.setText(data.getSnippet());
        }

        calculateDistance(data.getPosition(), tvDistance);

        AlertDialog dialog = builder.create();
        if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));

        dialogView.findViewById(R.id.btn_close).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.btn_delete).setOnClickListener(v -> {
            db.collection("geo_maps").document(data.getDocumentId()).delete().addOnSuccessListener(a -> {
                loadMarkersFromFirebase();
                dialog.dismiss();
            });
        });

        dialogView.findViewById(R.id.btn_navigate).setOnClickListener(v -> {
            String uri = String.format(Locale.ENGLISH, "google.navigation:q=%f,%f", data.getPosition().latitude, data.getPosition().longitude);
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            intent.setPackage("com.google.android.apps.maps");
            if (intent.resolveActivity(getPackageManager()) != null) startActivity(intent);
            else Toast.makeText(this, "Google Карты не установлены", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    private void calculateDistance(LatLng target, TextView tv) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(loc -> {
                if(loc != null) {
                    float[] results = new float[1];
                    Location.distanceBetween(loc.getLatitude(), loc.getLongitude(), target.latitude, target.longitude, results);
                    tv.setText(String.format(Locale.getDefault(), "%.0f м", results[0]));
                }
            });
        }
    }

    private void showMarkerList() {
        if (customMarkers.isEmpty()) {
            Toast.makeText(this, "Нет меток", Toast.LENGTH_SHORT).show();
            return;
        }
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                ArrayList<CustomMarkerData> list = new ArrayList<>();
                for (Marker m : customMarkers) list.add((CustomMarkerData) m.getTag());
                MarkerListBottomSheet.newInstance(list, location).show(getSupportFragmentManager(), "MarkerListBottomSheet");
            });
        }
    }

    @Override
    public void onFindMarker(CustomMarkerData markerData) {
        if (mMap != null) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(markerData.getPosition(), 17f));
            for (Marker m : customMarkers) {
                if (m.getPosition().equals(markerData.getPosition())) {
                    m.showInfoWindow();
                    break;
                }
            }
        }
    }

    private void setupCustomMapButtons() {
        ImageButton btnZoomIn = findViewById(R.id.btn_zoom_in);
        ImageButton btnZoomOut = findViewById(R.id.btn_zoom_out);
        ImageButton btnMyLocation = findViewById(R.id.btn_my_location);
        btnZoomIn.setOnClickListener(v -> { if (mMap != null) mMap.animateCamera(CameraUpdateFactory.zoomIn()); });
        btnZoomOut.setOnClickListener(v -> { if (mMap != null) mMap.animateCamera(CameraUpdateFactory.zoomOut()); });
        btnMyLocation.setOnClickListener(v -> { if (mMap != null) enableMyLocation(); });
    }

    private void enableMyLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (mMap != null) {
                mMap.setMyLocationEnabled(true);
                fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
                    if (location != null) mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(location.getLatitude(), location.getLongitude()), 15f));
                });
            }
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        }
    }
}