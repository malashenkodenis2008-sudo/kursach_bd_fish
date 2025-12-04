package com.flashden.kursachmobilebd;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
// import androidx.appcompat.app.AppCompatActivity; // Удалено
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.bumptech.glide.Glide;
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
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.Transaction;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MapActivity extends BaseActivity implements OnMapReadyCallback,
        GoogleMap.OnMapLongClickListener, AddMarkerBottomSheet.OnMarkerSaveListener,
        GoogleMap.OnMarkerClickListener, MarkerListBottomSheet.OnMarkerAction {

    private static final String TAG = "MapActivity";
    private final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    // Коллекция с доп инфой (Имя, Фамилия)
    private static final String COLLECTION_INFO = "aditional_information_for_user";
    // Коллекция с основными данными (Никнейм)
    private static final String COLLECTION_USERS = "Users";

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
        setupWindowInsets();

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();

        drawerLayout = findViewById(R.id.drawer_layout_map);
        ImageButton btnMenu = findViewById(R.id.btn_menu_map);
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        MaterialCardView searchBar = findViewById(R.id.search_bar_card);
        searchBar.setOnClickListener(v -> {
            Intent intent = new Intent(MapActivity.this, MapSearchActivity.class);
            mapSearchLauncher.launch(intent);
        });

        ImageButton btnMarkerList = findViewById(R.id.btn_marker_list);
        btnMarkerList.setOnClickListener(v -> showMarkerList());

        setupNavigationDrawer();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map_fragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);
    }

    private void showMarkerList() {
        if (customMarkers.isEmpty()) {
            Toast.makeText(this, "У вас еще нет сохраненных меток", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Нужно разрешение на геолокацию для расчета расстояния", Toast.LENGTH_SHORT).show();
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            ArrayList<CustomMarkerData> markerDataList = new ArrayList<>();
            for (Marker marker : customMarkers) {
                if (marker.getTag() instanceof CustomMarkerData) {
                    markerDataList.add((CustomMarkerData) marker.getTag());
                }
            }
            MarkerListBottomSheet bottomSheet = MarkerListBottomSheet.newInstance(markerDataList, location);
            bottomSheet.show(getSupportFragmentManager(), "MarkerListBottomSheet");
        });
    }

    @Override
    public void onFindMarker(CustomMarkerData markerData) {
        if (mMap != null) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(markerData.getPosition(), 17f), 1000, null);
            for (Marker marker : customMarkers) {
                if (marker.getPosition().equals(markerData.getPosition())) {
                    marker.showInfoWindow();
                    break;
                }
            }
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
        setupCustomMapButtons();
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
            updateMarkerInFirebase(markerData);
        } else {
            if ("Точки".equals(markerData.getIconType())) {
                db.collection("geo_maps")
                        .whereEqualTo("Document_ID", currentUser.getUid())
                        .whereEqualTo("Type", "Точки")
                        .get()
                        .addOnSuccessListener(queryDocumentSnapshots -> {
                            int currentPointsCount = queryDocumentSnapshots.size();
                            String newPointName = "Точка " + (currentPointsCount + 1);
                            CustomMarkerData finalMarkerData = new CustomMarkerData(
                                    markerData.getPosition(), newPointName, markerData.getSnippet(),
                                    markerData.getIconResId(), markerData.getIconType()
                            );
                            saveNewMarkerToFirebase(finalMarkerData, currentUser.getUid());
                        });
            } else {
                saveNewMarkerToFirebase(markerData, currentUser.getUid());
            }
        }
    }

    private void saveNewMarkerToFirebase(CustomMarkerData markerData, String userId) {
        final DocumentReference counterRef = db.collection("Auto_increment_schetchik_add_inf").document("geo_maps_counter");
        final DocumentReference newMarkerRef = db.collection("geo_maps").document();

        db.runTransaction((Transaction.Function<Void>) transaction -> {
            DocumentSnapshot counterSnap = transaction.get(counterRef);
            Long lastId = counterSnap.getLong("last_id");
            if (lastId == null) throw new FirebaseFirestoreException("Счетчик не найден!", FirebaseFirestoreException.Code.ABORTED);
            long newMapId = lastId + 1;

            Map<String, Object> newMarkerData = new HashMap<>();
            newMarkerData.put("ID_map", newMapId);
            newMarkerData.put("Document_ID", userId);
            newMarkerData.put("Point_name", markerData.getTitle());
            newMarkerData.put("Description", markerData.getSnippet());
            newMarkerData.put("Width", markerData.getPosition().latitude);
            newMarkerData.put("Longitude", markerData.getPosition().longitude);
            newMarkerData.put("Type", markerData.getIconType());
            newMarkerData.put("creationDate", FieldValue.serverTimestamp());

            transaction.set(newMarkerRef, newMarkerData);
            transaction.update(counterRef, "last_id", newMapId);
            return null;
        }).addOnSuccessListener(aVoid -> {
            loadMarkersFromFirebase();
            Toast.makeText(this, "Метка '" + markerData.getTitle() + "' добавлена", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> Toast.makeText(this, "Ошибка сохранения: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    private void updateMarkerInFirebase(CustomMarkerData markerData) {
        DocumentReference markerRef = db.collection("geo_maps").document(markerData.getDocumentId());

        Map<String, Object> updatedData = new HashMap<>();
        if (!"Точки".equals(markerData.getIconType())) {
            updatedData.put("Point_name", markerData.getTitle());
        }
        updatedData.put("Description", markerData.getSnippet());
        updatedData.put("Width", markerData.getPosition().latitude);
        updatedData.put("Longitude", markerData.getPosition().longitude);
        updatedData.put("Type", markerData.getIconType());

        markerRef.update(updatedData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(this, "Метка обновлена", Toast.LENGTH_SHORT).show();
                    loadMarkersFromFirebase();
                })
                .addOnFailureListener(e -> Toast.makeText(this, "Ошибка обновления: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void loadMarkersFromFirebase() {
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser == null || mMap == null) return;

        String userId = currentUser.getUid();
        db.collection("geo_maps").whereEqualTo("Document_ID", userId).get().addOnSuccessListener(queryDocumentSnapshots -> {
            for (Marker marker : customMarkers) {
                marker.remove();
            }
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

                    if (lat != null && lng != null && title != null && type != null) {
                        LatLng position = new LatLng(lat, lng);
                        int iconResId = getIconResourceForType(type);
                        CustomMarkerData markerData = new CustomMarkerData(position, title, snippet, iconResId, type, docId, date);
                        addMarkerToMap(markerData);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Ошибка парсинга метки из Firebase: " + document.getId(), e);
                }
            }
        }).addOnFailureListener(e -> Log.e(TAG, "Ошибка загрузки меток из Firebase", e));
    }

    private void addMarkerToMap(CustomMarkerData markerData) {
        if (mMap == null) return;
        BitmapDescriptor customIcon = createCustomMarkerBitmap(this, markerData);
        if (customIcon != null) {
            MarkerOptions markerOptions = new MarkerOptions()
                    .position(markerData.getPosition())
                    .title(markerData.getTitle())
                    .snippet(markerData.getSnippet())
                    .icon(customIcon)
                    .anchor(0.5f, 1.0f);
            Marker newMarker = mMap.addMarker(markerOptions);
            if (newMarker != null) {
                newMarker.setTag(markerData);
                customMarkers.add(newMarker);
            }
        }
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
        LayoutInflater inflater = this.getLayoutInflater();
        View dialogView = inflater.inflate(R.layout.dialog_marker_details, null);
        builder.setView(dialogView);

        TextView tvTitle = dialogView.findViewById(R.id.tv_marker_title);
        TextView tvDate = dialogView.findViewById(R.id.tv_marker_date);
        TextView tvLat = dialogView.findViewById(R.id.tv_marker_lat);
        TextView tvLng = dialogView.findViewById(R.id.tv_marker_lng);
        TextView tvDistance = dialogView.findViewById(R.id.tv_marker_distance);
        LinearLayout layoutComment = dialogView.findViewById(R.id.layout_comment);
        TextView tvComment = dialogView.findViewById(R.id.tv_marker_comment);
        Button btnDelete = dialogView.findViewById(R.id.btn_delete);
        Button btnEdit = dialogView.findViewById(R.id.btn_edit);
        Button btnClose = dialogView.findViewById(R.id.btn_close);
        Button btnNavigate = dialogView.findViewById(R.id.btn_navigate);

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

        final AlertDialog dialog = builder.create();

        btnClose.setOnClickListener(v -> dialog.dismiss());

        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Удаление метки")
                    .setMessage("Вы уверены, что хотите удалить метку '" + data.getTitle() + "'?")
                    .setPositiveButton("Удалить", (dialogInterface, i) -> {
                        db.collection("geo_maps").document(data.getDocumentId()).delete()
                                .addOnSuccessListener(aVoid -> {
                                    Toast.makeText(MapActivity.this, "Метка удалена", Toast.LENGTH_SHORT).show();
                                    loadMarkersFromFirebase();
                                    dialog.dismiss();
                                })
                                .addOnFailureListener(e -> {
                                    Toast.makeText(MapActivity.this, "Ошибка удаления", Toast.LENGTH_SHORT).show();
                                    dialog.dismiss();
                                });
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        });

        btnEdit.setOnClickListener(v -> {
            AddMarkerBottomSheet editSheet = AddMarkerBottomSheet.newInstanceForEdit(data);
            editSheet.show(getSupportFragmentManager(), "EditMarkerBottomSheet");
            dialog.dismiss();
        });

        btnNavigate.setOnClickListener(v -> {
            String uri = String.format(Locale.ENGLISH, "https://www.google.com/maps/dir/?api=1&destination=%f,%f",
                    data.getPosition().latitude, data.getPosition().longitude);
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            mapIntent.setPackage("com.google.android.apps.maps");

            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
                dialog.dismiss();
            } else {
                Toast.makeText(this, "Приложение Google Карты не установлено.", Toast.LENGTH_LONG).show();
            }
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private void calculateDistance(LatLng markerPosition, TextView distanceTextView) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            distanceTextView.setText("Нет разрешений");
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                float[] results = new float[1];
                Location.distanceBetween(location.getLatitude(), location.getLongitude(),
                        markerPosition.latitude, markerPosition.longitude, results);
                float distanceInMeters = results[0];

                if (distanceInMeters > 1000) {
                    distanceTextView.setText(String.format(Locale.getDefault(), "%.1f км", distanceInMeters / 1000));
                } else {
                    distanceTextView.setText(String.format(Locale.getDefault(), "%.0f м", distanceInMeters));
                }
            } else {
                distanceTextView.setText("Неизвестно");
            }
        });
    }

    private BitmapDescriptor createCustomMarkerBitmap(Context context, CustomMarkerData markerData) {
        View markerView = ((LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE))
                .inflate(R.layout.custom_marker_layout, null);
        TextView markerText = markerView.findViewById(R.id.marker_text);
        ImageView markerIcon = markerView.findViewById(R.id.marker_icon);
        markerText.setText(markerData.getTitle());
        markerIcon.setImageResource(markerData.getIconResId());
        markerView.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        markerView.layout(0, 0, markerView.getMeasuredWidth(), markerView.getMeasuredHeight());
        final Bitmap bitmap = Bitmap.createBitmap(markerView.getMeasuredWidth(), markerView.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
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
            default: return 0;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
        MainActivity.attachVideoTo(this);
    }
    private void setupCustomMapButtons() {
        ImageButton btnZoomIn = findViewById(R.id.btn_zoom_in);
        ImageButton btnZoomOut = findViewById(R.id.btn_zoom_out);
        ImageButton btnMyLocation = findViewById(R.id.btn_my_location);
        btnZoomIn.setOnClickListener(v -> { if (mMap != null) mMap.animateCamera(CameraUpdateFactory.zoomIn()); });
        btnZoomOut.setOnClickListener(v -> { if (mMap != null) mMap.animateCamera(CameraUpdateFactory.zoomOut()); });
        btnMyLocation.setOnClickListener(v -> {
            if (mMap != null && ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                getDeviceLocation();
            } else {
                enableMyLocation();
            }
        });
    }
    private void enableMyLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            if (mMap != null) {
                mMap.setMyLocationEnabled(true);
                getDeviceLocation();
            }
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        }
    }
    private void getDeviceLocation() {
        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
            fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                if (location != null) {
                    LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                    if (mMap != null) {
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f));
                    }
                } else {
                    LatLng minsk = new LatLng(53.902284, 27.561831);
                    if (mMap != null) {
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(minsk, 12f));
                    }
                }
            });
        } catch (SecurityException e) {
            Log.e(TAG, "Security Exception in getDeviceLocation", e);
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableMyLocation();
            } else {
                Toast.makeText(this, "Разрешение на геолокацию не предоставлено.", Toast.LENGTH_SHORT).show();
            }
        }
    }
    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_map);
        navigationView.setCheckedItem(R.id.nav_maps);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            Menu menu = navigationView.getMenu();

            if (id == R.id.nav_literature) {
                boolean isVisible = menu.findItem(R.id.nav_sub_rods).isVisible();
                menu.setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }

            drawerLayout.closeDrawer(GravityCompat.START);
            if (id == R.id.nav_maps) return true;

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
                } else if (id == R.id.nav_collection) {
                    intent = new Intent(this, CollectionActivity.class);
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
        updateNavHeader();
    }
    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_map);
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String email = userDataManager.getEmail();
            if (TextUtils.isEmpty(email)) email = user.getEmail();
            tvUserEmail.setText(email);

            String cachedName = userDataManager.getFirstName();
            if (!TextUtils.isEmpty(cachedName)) tvUsername.setText(cachedName);
            else if (!TextUtils.isEmpty(userDataManager.getUsername())) tvUsername.setText(userDataManager.getUsername());
            else tvUsername.setText("Загрузка...");

            String cachedPhoto = userDataManager.getProfileImageUrl();
            if (!TextUtils.isEmpty(cachedPhoto)) {
                Glide.with(this).load(cachedPhoto).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
            }

            // --- ЗАГРУЗКА ИЗ FIREBASE (ПРИНУДИТЕЛЬНАЯ) ---
            db.collection(COLLECTION_USERS).document(user.getUid()).get()
                    .addOnSuccessListener(documentSnapshot -> {
                        if (documentSnapshot.exists()) {
                            String username = documentSnapshot.getString("username");
                            if (username != null && !username.isEmpty()) {
                                userDataManager.setUsername(username);
                                if (tvUsername.getText().toString().equals("Загрузка...") || tvUsername.getText().toString().isEmpty()) {
                                    tvUsername.setText(username);
                                }
                            }
                        }
                        db.collection(COLLECTION_INFO).document(user.getUid()).get()
                                .addOnSuccessListener(infoSnap -> {
                                    if (infoSnap.exists()) {
                                        String photoUrl = infoSnap.getString("profileImageUrl");
                                        if (photoUrl != null && !photoUrl.isEmpty()) {
                                            userDataManager.setProfileImageUrl(photoUrl);
                                            Glide.with(this).load(photoUrl).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);
                                        }
                                        String firstName = infoSnap.getString("firstName");
                                        if (firstName != null && !firstName.isEmpty() && !firstName.equals("Nil")) {
                                            userDataManager.setFirstName(firstName);
                                            tvUsername.setText(firstName);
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
            ivProfilePic.setImageResource(R.drawable.ic_menu_profile);
            ivProfilePic.setOnClickListener(v -> {
                startActivity(new Intent(MapActivity.this, LoginActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });
        }
    }
    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.map_root), (v, insets) -> {
            int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
            View searchBar = findViewById(R.id.search_bar_card);
            if(searchBar != null){
                RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) searchBar.getLayoutParams();
                params.topMargin = topInset + (int) (16 * getResources().getDisplayMetrics().density);
                searchBar.setLayoutParams(params);
            }
            return insets;
        });
    }
}