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
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.bumptech.glide.Glide;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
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

import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
// ВАЖНО: Правильный импорт для MapTileIndex
import org.osmdroid.util.MapTileIndex;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.tileprovider.tilesource.XYTileSource;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider;
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MapActivity extends BaseActivity implements AddMarkerBottomSheet.OnMarkerSaveListener, MarkerListBottomSheet.OnMarkerAction {

    private static final String TAG = "MapActivity";
    private static final String COLLECTION_INFO = "aditional_information_for_user";
    private static final String COLLECTION_USERS = "Users";
    private final int LOCATION_PERMISSION_REQUEST_CODE = 1;

    private MapView mMap; // OSM MapView
    private MyLocationNewOverlay mLocationOverlay;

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
                    double[] coords = result.getData().getDoubleArrayExtra("place_coords");
                    if (coords != null && mMap != null) {
                        GeoPoint point = new GeoPoint(coords[0], coords[1]);

                        if (searchMarker != null) searchMarker.remove(mMap);

                        mMap.getController().animateTo(point);
                        mMap.getController().setZoom(15.0);

                        searchMarker = new Marker(mMap);
                        searchMarker.setPosition(point);
                        searchMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
                        searchMarker.setTitle("Результат поиска");
                        mMap.getOverlays().add(searchMarker);
                        mMap.invalidate();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Context ctx = getApplicationContext();
        Configuration.getInstance().load(ctx, PreferenceManager.getDefaultSharedPreferences(ctx));
        Configuration.getInstance().setUserAgentValue(getPackageName());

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

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        mMap = findViewById(R.id.map_view);
        if (mMap != null) {
            // --- НАСТРОЙКА: КАРТА НА РУССКОМ (GOOGLE TILES) ---
            XYTileSource googleMapsSource = new XYTileSource(
                    "Google-Roads",
                    0, 20, 256, ".png",
                    new String[] {
                            "https://mt0.google.com/vt/lyrs=m&hl=ru&x=",
                            "https://mt1.google.com/vt/lyrs=m&hl=ru&x=",
                            "https://mt2.google.com/vt/lyrs=m&hl=ru&x=",
                            "https://mt3.google.com/vt/lyrs=m&hl=ru&x="
                    }
            ) {
                @Override
                public String getTileURLString(long pMapTileIndex) {
                    return getBaseUrl() + MapTileIndex.getX(pMapTileIndex) + "&y=" + MapTileIndex.getY(pMapTileIndex) + "&z=" + MapTileIndex.getZoom(pMapTileIndex);
                }
            };
            mMap.setTileSource(googleMapsSource);

            // Отключаем встроенные кнопки зума
            mMap.setBuiltInZoomControls(false);
            mMap.setMultiTouchControls(true);

            mMap.getController().setZoom(10.0);
            GeoPoint startPoint = new GeoPoint(53.902284, 27.561831); // Минск
            mMap.getController().setCenter(startPoint);

            // Обработка долгого нажатия на карту (создание метки)
            MapEventsReceiver mReceive = new MapEventsReceiver() {
                @Override
                public boolean singleTapConfirmedHelper(GeoPoint p) {
                    // Закрываем все открытые "облачка" при клике на пустое место
                    mMap.getOverlays().forEach(overlay -> {
                        if (overlay instanceof Marker) {
                            ((Marker) overlay).closeInfoWindow();
                        }
                    });
                    return false;
                }

                @Override
                public boolean longPressHelper(GeoPoint p) {
                    onMapLongClick(p);
                    return true;
                }
            };
            MapEventsOverlay OverlayEvents = new MapEventsOverlay(mReceive);
            mMap.getOverlays().add(0, OverlayEvents);
        }

        setupCustomMapButtons();
        setupNavigationDrawer();
        enableMyLocation();
        loadMarkersFromFirebase();
    }

    public void onMapLongClick(GeoPoint point) {
        AddMarkerBottomSheet bottomSheet = AddMarkerBottomSheet.newInstance(point);
        bottomSheet.show(getSupportFragmentManager(), "AddMarkerBottomSheet");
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
                if (marker.getRelatedObject() instanceof CustomMarkerData) {
                    markerDataList.add((CustomMarkerData) marker.getRelatedObject());
                }
            }
            MarkerListBottomSheet bottomSheet = MarkerListBottomSheet.newInstance(markerDataList, location);
            bottomSheet.show(getSupportFragmentManager(), "MarkerListBottomSheet");
        });
    }

    @Override
    public void onFindMarker(CustomMarkerData markerData) {
        if (mMap != null) {
            mMap.getController().animateTo(markerData.getPosition());
            mMap.getController().setZoom(17.0);

            for (Marker marker : customMarkers) {
                GeoPoint p1 = marker.getPosition();
                GeoPoint p2 = markerData.getPosition();
                if (p1.getLatitude() == p2.getLatitude() && p1.getLongitude() == p2.getLongitude()) {
                    marker.showInfoWindow();
                    break;
                }
            }
        }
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
            newMarkerData.put("Width", markerData.getPosition().getLatitude());
            newMarkerData.put("Longitude", markerData.getPosition().getLongitude());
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
        updatedData.put("Width", markerData.getPosition().getLatitude());
        updatedData.put("Longitude", markerData.getPosition().getLongitude());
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
                marker.remove(mMap);
            }
            customMarkers.clear();
            mMap.invalidate();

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
                        GeoPoint position = new GeoPoint(lat, lng);
                        int iconResId = getIconResourceForType(type);
                        CustomMarkerData markerData = new CustomMarkerData(position, title, snippet, iconResId, type, docId, date);
                        addMarkerToMap(markerData);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Ошибка парсинга метки из Firebase: " + document.getId(), e);
                }
            }
            mMap.invalidate();
        }).addOnFailureListener(e -> Log.e(TAG, "Ошибка загрузки меток из Firebase", e));
    }

    private void addMarkerToMap(CustomMarkerData markerData) {
        if (mMap == null) return;

        Marker marker = new Marker(mMap);
        marker.setPosition(markerData.getPosition());

        marker.setTitle(markerData.getTitle());
        marker.setSubDescription(markerData.getSnippet());

        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);

        // Уменьшаем иконку
        Drawable resizedIcon = resizeDrawable(markerData.getIconResId());
        if (resizedIcon != null) {
            marker.setIcon(resizedIcon);
        } else {
            marker.setIcon(ContextCompat.getDrawable(this, markerData.getIconResId()));
        }

        marker.setRelatedObject(markerData);

        // Логика клика: сначала облачко, потом редактирование
        marker.setOnMarkerClickListener((m, mapView) -> {
            if (m.isInfoWindowShown()) {
                m.closeInfoWindow();
                CustomMarkerData data = (CustomMarkerData) m.getRelatedObject();
                showMarkerDetailsDialog(data);
            } else {
                // Закрываем другие
                for(Marker other : customMarkers) other.closeInfoWindow();

                m.showInfoWindow();
                mapView.getController().animateTo(m.getPosition());
            }
            return true;
        });

        mMap.getOverlays().add(marker);
        customMarkers.add(marker);
    }

    private Drawable resizeDrawable(int imageResId) {
        int sizeDp = 48;
        int sizePx = (int) (sizeDp * getResources().getDisplayMetrics().density);

        Drawable drawable = ContextCompat.getDrawable(this, imageResId);
        if (drawable == null) return null;

        Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);

        return new BitmapDrawable(getResources(), bitmap);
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
        tvLat.setText(String.format(Locale.getDefault(), "%.6f", data.getPosition().getLatitude()));
        tvLng.setText(String.format(Locale.getDefault(), "%.6f", data.getPosition().getLongitude()));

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
            String uri = String.format(Locale.ENGLISH, "google.navigation:q=%f,%f",
                    data.getPosition().getLatitude(), data.getPosition().getLongitude());
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));

            if (mapIntent.resolveActivity(getPackageManager()) != null) {
                startActivity(mapIntent);
                dialog.dismiss();
            } else {
                Toast.makeText(this, "Приложение навигации не найдено.", Toast.LENGTH_LONG).show();
            }
        });

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private void calculateDistance(GeoPoint markerPosition, TextView distanceTextView) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            distanceTextView.setText("Нет разрешений");
            return;
        }
        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                float[] results = new float[1];
                Location.distanceBetween(location.getLatitude(), location.getLongitude(),
                        markerPosition.getLatitude(), markerPosition.getLongitude(), results);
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
    protected void onResume() {
        super.onResume();
        updateNavHeader();
        MainActivity.attachVideoTo(this);
        if (mMap != null) mMap.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mMap != null) mMap.onPause();
    }

    private void setupCustomMapButtons() {
        ImageButton btnZoomIn = findViewById(R.id.btn_zoom_in);
        ImageButton btnZoomOut = findViewById(R.id.btn_zoom_out);
        ImageButton btnMyLocation = findViewById(R.id.btn_my_location);

        btnZoomIn.setOnClickListener(v -> { if (mMap != null) mMap.getController().zoomIn(); });
        btnZoomOut.setOnClickListener(v -> { if (mMap != null) mMap.getController().zoomOut(); });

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
                if (mLocationOverlay == null) {
                    mLocationOverlay = new MyLocationNewOverlay(new GpsMyLocationProvider(this), mMap);
                    mLocationOverlay.enableMyLocation();
                    mMap.getOverlays().add(mLocationOverlay);
                }
                getDeviceLocation();
            }
        } else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    private void getDeviceLocation() {
        if (mLocationOverlay != null && mLocationOverlay.getMyLocation() != null) {
             mMap.getController().animateTo(mLocationOverlay.getMyLocation());
             mMap.getController().setZoom(15.0);
        } else {
             try {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    return;
                }
                fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
                    if (location != null) {
                        GeoPoint currentLatLng = new GeoPoint(location.getLatitude(), location.getLongitude());
                        if (mMap != null) {
                            mMap.getController().animateTo(currentLatLng);
                            mMap.getController().setZoom(15.0);
                        }
                    }
                });
            } catch (SecurityException e) {
                Log.e(TAG, "Security Exception", e);
            }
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
        if (navigationView == null) return;

        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            String email = user.getEmail();
            tvUserEmail.setText(email);

            String cachedName = userDataManager.getFirstName();
            if (!TextUtils.isEmpty(cachedName)) tvUsername.setText(cachedName);
            else if (!TextUtils.isEmpty(userDataManager.getUsername())) tvUsername.setText(userDataManager.getUsername());
            else tvUsername.setText("Пользователь");

            String cachedPhoto = userDataManager.getProfileImageUrl();
            if (!TextUtils.isEmpty(cachedPhoto)) Glide.with(this).load(cachedPhoto).placeholder(R.drawable.ic_menu_profile).into(ivProfilePic);

             db.collection(COLLECTION_USERS).document(user.getUid()).get()
                    .addOnSuccessListener(snap -> {
                        if(snap.exists()){
                            String username = snap.getString("username");
                            userDataManager.setUsername(username);
                            if(tvUsername.getText().toString().equals("Пользователь")) tvUsername.setText(username);
                        }
                    });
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
            int topInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()).top;
            View searchBar = findViewById(R.id.search_bar_card);
            if(searchBar != null){
                android.widget.RelativeLayout.LayoutParams params = (android.widget.RelativeLayout.LayoutParams) searchBar.getLayoutParams();
                params.topMargin = topInset + (int) (16 * getResources().getDisplayMetrics().density);
                searchBar.setLayoutParams(params);
            }
            return insets;
        });
    }
}