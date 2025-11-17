package com.flashden.kursachmobilebd;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;
import com.bumptech.glide.Glide;
import com.google.android.material.navigation.NavigationView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class FishingForecastActivity extends AppCompatActivity {

    private static final String API_KEY = "4ea12750e83341aeb38184051252810";
    private static final String DEFAULT_CITY = "Минск";
    private static final String FB_COLLECTION = "prognoz_klev";
    private static final String USERS_COLLECTION = "Users";
    private static final String ADDITIONAL_INFO_COLLECTION = "aditional_information_for_user";

    private DrawerLayout drawerLayout;
    private TextView tvToolbarCity, tvToolbarRegion;
    private ViewPager2 viewPager;
    private WeatherService weatherService;
    private FirebaseAuth mAuth;
    private FirebaseFirestore db;
    private UserDataManager userDataManager;
    private ImageButton btnRefresh;
    private Animation rotateAnimation;
    private String currentCity = DEFAULT_CITY;
    private String currentFish = "Голавль";
    private WeatherApiResponse lastWeatherResponse;

    private final ActivityResultLauncher<Intent> locationsLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    String selectedCity = result.getData().getStringExtra("selected_city");
                    if (selectedCity != null) {
                        fetchWeather(selectedCity);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_fishing_forecast);

        rotateAnimation = AnimationUtils.loadAnimation(this, R.anim.rotate_animation);

        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);

        View root = findViewById(R.id.fishing_root_container);
        if (root != null) {
            ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
                int topInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).top;
                v.setPadding(0, topInset, 0, 0);
                return insets;
            });
        }

        initFirebase();
        initViews();
        initApi();
        setupNavigationDrawer();
        setupFishSelectionDrawer();
        loadLastSelectedCity();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateNavHeader();
    }

    private void initFirebase() {
        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();
        userDataManager = UserDataManager.getInstance();
    }

    private void initViews() {
        drawerLayout = findViewById(R.id.drawer_layout_fishing);
        tvToolbarCity = findViewById(R.id.tvToolbarCity);
        tvToolbarRegion = findViewById(R.id.tvToolbarRegion);
        viewPager = findViewById(R.id.viewPagerFishing);
        ImageButton btnMenu = findViewById(R.id.btnMenuFishing);
        ImageButton btnSearch = findViewById(R.id.btnSearchCity);
        ImageButton btnSelectFish = findViewById(R.id.btnSelectFish);
        btnRefresh = findViewById(R.id.btnRefresh);

        btnRefresh.setOnClickListener(v -> {
            btnRefresh.startAnimation(rotateAnimation);
            fetchWeather(currentCity);
        });

        viewPager.setUserInputEnabled(true);
        btnMenu.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));
        btnSearch.setOnClickListener(v -> {
            Intent intent = new Intent(FishingForecastActivity.this, SelectLocationActivity.class);
            locationsLauncher.launch(intent);
        });
        btnSelectFish.setOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.END));
    }

    private void initApi() {
        Retrofit retrofit = new Retrofit.Builder().baseUrl(WeatherService.BASE_URL).addConverterFactory(GsonConverterFactory.create()).build();
        weatherService = retrofit.create(WeatherService.class);
    }

    private void setupNavigationDrawer() {
        NavigationView navigationView = findViewById(R.id.nav_view_fishing);
        navigationView.setCheckedItem(R.id.nav_fishing);

        navigationView.setNavigationItemSelectedListener(item -> {
            int id = item.getItemId();
            Menu menu = navigationView.getMenu();

            if (id == R.id.nav_literature) {
                boolean isVisible = menu.findItem(R.id.nav_sub_rods).isVisible();
                menu.setGroupVisible(R.id.group_submenu, !isVisible);
                return true;
            }

            if (id == R.id.nav_sub_fish || id == R.id.nav_sub_rods || id == R.id.nav_sub_reels || id == R.id.nav_sub_lines) {
                Toast.makeText(this, "Раздел в разработке", Toast.LENGTH_SHORT).show();
                item.setChecked(true);
                return true;
            }

            drawerLayout.closeDrawer(GravityCompat.START);
            menu.setGroupVisible(R.id.group_submenu, false);

            new Handler().postDelayed(() -> {
                if (id == R.id.nav_profile) {
                    startActivity(new Intent(this, ProfileActivity.class));
                } else if (id == R.id.nav_weather) {
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                } else if (id == R.id.nav_camera) {
                    startActivity(new Intent(this, SmartCameraActivity.class));
                } else if (id == R.id.nav_collection) {
                    startActivity(new Intent(this, CollectionActivity.class));
                } else if (id == R.id.nav_maps) {
                    startActivity(new Intent(this, MapActivity.class));
                }
            }, 250);

            return true;
        });
    }

    private void setupFishSelectionDrawer() {
        NavigationView fishNavView = findViewById(R.id.nav_view_fish_list);
        RecyclerView rvFishList = fishNavView.findViewById(R.id.rvFishList);
        rvFishList.setLayoutManager(new LinearLayoutManager(this));

        FishAdapter fishAdapter = new FishAdapter(FishingBiteCalculator.getAllFish(), fish -> {
            currentFish = fish.getName();

            drawerLayout.closeDrawer(GravityCompat.END);
            if (lastWeatherResponse != null) {
                updateUI(lastWeatherResponse);
            }
        });
        rvFishList.setAdapter(fishAdapter);
    }

    private void updateNavHeader() {
        NavigationView navigationView = findViewById(R.id.nav_view_fishing);
        View headerView = navigationView.getHeaderView(0);
        TextView tvUsername = headerView.findViewById(R.id.tvUsername);
        TextView tvUserEmail = headerView.findViewById(R.id.tvUserEmail);
        ImageView ivProfilePic = headerView.findViewById(R.id.ivProfilePic);

        FirebaseUser user = mAuth.getCurrentUser();
        if (user != null) {
            tvUserEmail.setText(user.getEmail());

            db.collection(ADDITIONAL_INFO_COLLECTION).document(user.getUid()).get()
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
                startActivity(new Intent(FishingForecastActivity.this, ProfileActivity.class));
                drawerLayout.closeDrawer(GravityCompat.START);
            });
            if (!TextUtils.isEmpty(userDataManager.firstName)) {
                tvUsername.setText(userDataManager.firstName);
            } else if (!TextUtils.isEmpty(userDataManager.username)) {
                tvUsername.setText(userDataManager.username);
            } else {
                tvUsername.setText("Загрузка...");
                db.collection(USERS_COLLECTION).document(user.getUid()).get().addOnSuccessListener(userDoc -> {
                    if (userDoc.exists()) {
                        userDataManager.username = userDoc.getString("username");
                    }
                    db.collection(ADDITIONAL_INFO_COLLECTION).document(user.getUid()).get().addOnSuccessListener(additionalInfoDoc -> {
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

    private void fetchWeather(String city) {
        if (city == null || city.isEmpty()) {
            Toast.makeText(this, "Город не указан", Toast.LENGTH_SHORT).show();
            if (btnRefresh != null) btnRefresh.clearAnimation();
            return;
        }
        currentCity = city;
        weatherService.getForecast(API_KEY, city, 7, "ru").enqueue(new Callback<WeatherApiResponse>() {
            @Override
            public void onResponse(@NonNull Call<WeatherApiResponse> call, @NonNull Response<WeatherApiResponse> response) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (btnRefresh != null) btnRefresh.clearAnimation();
                    if (response.isSuccessful() && response.body() != null) {
                        WeatherApiResponse weatherData = response.body();
                        String locationTzId = weatherData.location.tzId;
                        if (locationTzId == null || locationTzId.isEmpty()) {
                            locationTzId = TimeZone.getDefault().getID();
                        }
                        List<WeatherApiResponse.ForecastDay> allDays = weatherData.forecast.forecastday;
                        List<WeatherApiResponse.ForecastDay> futureDays = new ArrayList<>();
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
                        sdf.setTimeZone(TimeZone.getTimeZone(locationTzId));
                        String todayDateString = sdf.format(new Date());

                        for (WeatherApiResponse.ForecastDay day : allDays) {
                            if (day.date.compareTo(todayDateString) >= 0) {
                                futureDays.add(day);
                            }
                        }
                        if (!futureDays.isEmpty()) {
                            weatherData.forecast.forecastday = futureDays;
                            lastWeatherResponse = weatherData;
                            updateUI(lastWeatherResponse);
                        } else {
                            Toast.makeText(FishingForecastActivity.this, "Не удалось получить актуальный прогноз", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        Toast.makeText(FishingForecastActivity.this, "Ошибка: Город не найден", Toast.LENGTH_LONG).show();
                    }
                }, 1000);
            }

            @Override
            public void onFailure(@NonNull Call<WeatherApiResponse> call, @NonNull Throwable t) {
                new Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (btnRefresh != null) btnRefresh.clearAnimation();
                    Toast.makeText(FishingForecastActivity.this, "Сетевая ошибка: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }, 1000);
            }
        });
    }

    private void updateUI(WeatherApiResponse data) {
        tvToolbarCity.setText(data.location.name);
        tvToolbarRegion.setText(data.location.region);
        String timeZoneId = data.location.tzId;
        FishingPagerAdapter adapter = new FishingPagerAdapter(this, data, currentFish, timeZoneId);
        viewPager.setAdapter(adapter);
        viewPager.setCurrentItem(0, false);
    }

    private void loadLastSelectedCity() {
        FirebaseUser user = mAuth.getCurrentUser();
        if (user == null) {
            fetchWeather(DEFAULT_CITY);
            return;
        }
        DocumentReference docRef = db.collection(FB_COLLECTION).document(user.getUid());
        docRef.get().addOnSuccessListener(documentSnapshot -> {
            if (documentSnapshot.exists() && documentSnapshot.contains("Locations")) {
                List<String> cities = (List<String>) documentSnapshot.get("Locations");
                if (cities != null && !cities.isEmpty()) {
                    currentCity = cities.get(cities.size() - 1);
                } else {
                    currentCity = DEFAULT_CITY;
                }
            } else {
                currentCity = DEFAULT_CITY;
            }
            fetchWeather(currentCity);
        }).addOnFailureListener(e -> {
            fetchWeather(DEFAULT_CITY);
        });
    }

    private static class FishingPagerAdapter extends FragmentStateAdapter {
        private final WeatherApiResponse weatherData;
        private final String selectedFish;
        private final String timeZoneId;

        public FishingPagerAdapter(@NonNull FragmentActivity fragmentActivity, WeatherApiResponse data, String selectedFish, String timeZoneId) {
            super(fragmentActivity);
            this.weatherData = data;
            this.selectedFish = selectedFish;
            this.timeZoneId = timeZoneId;
        }

        @NonNull
        @Override
        public Fragment createFragment(int position) {
            WeatherApiResponse.ForecastDay currentDay = weatherData.forecast.forecastday.get(position);
            WeatherApiResponse.ForecastDay nextDay = null;
            if (position + 1 < weatherData.forecast.forecastday.size()) {
                nextDay = weatherData.forecast.forecastday.get(position + 1);
            }
            return FishingDayFragment.newInstance(currentDay, nextDay, selectedFish, timeZoneId);
        }

        @Override
        public int getItemCount() {
            return Math.min(weatherData.forecast.forecastday.size(), 6);
        }
    }

    public static class FishingDayFragment extends Fragment {
        private static final String ARG_FORECAST_DAY = "forecast_day";
        private static final String ARG_NEXT_DAY = "next_day";
        private static final String ARG_FISH = "fish";
        private static final String ARG_TIMEZONE = "timezone";

        public static FishingDayFragment newInstance(WeatherApiResponse.ForecastDay day, @Nullable WeatherApiResponse.ForecastDay nextDay, String fish, String timeZoneId) {
            FishingDayFragment fragment = new FishingDayFragment();
            Bundle args = new Bundle();
            args.putSerializable(ARG_FORECAST_DAY, day);
            if (nextDay != null) {
                args.putSerializable(ARG_NEXT_DAY, nextDay);
            }
            args.putString(ARG_FISH, fish);
            args.putString(ARG_TIMEZONE, timeZoneId);
            fragment.setArguments(args);
            return fragment;
        }

        @Nullable
        @Override
        public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
            return inflater.inflate(R.layout.fragment_fishing_day, container, false);
        }

        @Override
        public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
            super.onViewCreated(view, savedInstanceState);
            if (getArguments() == null) return;

            WeatherApiResponse.ForecastDay forecastDay = (WeatherApiResponse.ForecastDay) getArguments().getSerializable(ARG_FORECAST_DAY);
            WeatherApiResponse.ForecastDay nextDay = (WeatherApiResponse.ForecastDay) getArguments().getSerializable(ARG_NEXT_DAY);
            String selectedFish = getArguments().getString(ARG_FISH);
            String timeZoneId = getArguments().getString(ARG_TIMEZONE);

            if (forecastDay == null) return;

            populateMainInfo(view, forecastDay);
            populateBiteForecast(view, forecastDay, selectedFish);
            setupHourlyRecycler(view, forecastDay, nextDay, timeZoneId);
            populateTimestamp(view);
        }

        private void populateMainInfo(View view, WeatherApiResponse.ForecastDay day) {
            TextView tvDate = view.findViewById(R.id.value_date);
            TextView tvPressure = view.findViewById(R.id.value_pressure);
            TextView tvWind = view.findViewById(R.id.value_wind);
            TextView tvSunrise = view.findViewById(R.id.value_sunrise);
            TextView tvMoon = view.findViewById(R.id.value_moon);
            TextView tvGeo = view.findViewById(R.id.tvGeo);
            TextView tvHumidity = view.findViewById(R.id.tvHumidity);
            TextView tvCloud = view.findViewById(R.id.tvCloud);

            tvDate.setText(formatDate(day.dateEpoch));
            WeatherApiResponse.Hour noonHour = getRepresentableHour(day, getArguments().getString(ARG_TIMEZONE));
            tvPressure.setText(String.format(Locale.getDefault(), "%.1f мм рт.с.", noonHour.pressureMb * 0.750062));

            String russianWindDir = convertWindDirectionToRussian(noonHour.windDir);
            tvWind.setText(String.format(Locale.getDefault(), "%.0f м/с - %s", noonHour.windKph / 3.6, russianWindDir));

            tvSunrise.setText(String.format("%s - %s", SunMoonArcView.formatTo24h(day.astro.sunrise), SunMoonArcView.formatTo24h(day.astro.sunset)));
            tvMoon.setText(String.format(Locale.getDefault(), "%s - %s (%s)", SunMoonArcView.formatTo24h(day.astro.moonrise), SunMoonArcView.formatTo24h(day.astro.moonset), day.astro.moon_illumination));
            tvGeo.setText("N/A");
            tvHumidity.setText(String.format(Locale.getDefault(), "%.0f%%", day.day.avghumidity));
            tvCloud.setText(String.format(Locale.getDefault(), "%d%%", noonHour.cloud));
        }

        private String convertWindDirectionToRussian(String windDir) {
            if (windDir == null || windDir.isEmpty()) {
                return "-";
            }
            return windDir.replace("N", "С")
                    .replace("S", "Ю")
                    .replace("E", "В")
                    .replace("W", "З");
        }

        private void populateBiteForecast(View view, WeatherApiResponse.ForecastDay day, String fish) {
            LinearLayout llBiteIndicator = view.findViewById(R.id.llBiteIndicator);
            TextView tvSelectedFish = view.findViewById(R.id.tvSelectedFish);
            int score = FishingBiteCalculator.calculateBiteScore(day.day, fish);
            llBiteIndicator.removeAllViews();
            for (int i = 0; i < 5; i++) {
                ImageView fishIcon = new ImageView(getContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dpToPx(24), dpToPx(24));
                if (i > 0) params.setMarginStart(dpToPx(4));
                fishIcon.setLayoutParams(params);
                fishIcon.setImageResource(R.drawable.ic_fish_bite);
                fishIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                fishIcon.setColorFilter(Color.WHITE);
                fishIcon.setAlpha(i < score ? 1.0f : 0.4f);
                llBiteIndicator.addView(fishIcon);
            }
            tvSelectedFish.setText(fish);
        }

        private int dpToPx(int dp) {
            float density = getResources().getDisplayMetrics().density;
            return Math.round((float) dp * density);
        }

        private void setupHourlyRecycler(View view, WeatherApiResponse.ForecastDay day, @Nullable WeatherApiResponse.ForecastDay nextDay, String timeZoneId) {
            RecyclerView rv = view.findViewById(R.id.rvHourlyFishing);
            rv.setLayoutManager(new GridLayoutManager(getContext(), 4));
            List<WeatherApiResponse.Hour> hoursToShow = new ArrayList<>();
            if (isToday(day.date, timeZoneId)) {
                List<WeatherApiResponse.Hour> futureHours = new ArrayList<>();
                long currentTimeEpoch = new Date().getTime() / 1000L;
                for (WeatherApiResponse.Hour hour : day.hour) {
                    if (hour.timeEpoch >= currentTimeEpoch) {
                        futureHours.add(hour);
                    }
                }
                if (nextDay != null) {
                    futureHours.addAll(nextDay.hour);
                }
                if (!futureHours.isEmpty()) {
                    hoursToShow.add(futureHours.get(0));
                    for (int i = 1; i < futureHours.size() && hoursToShow.size() < 8; i++) {
                        if (futureHours.get(i).timeEpoch - hoursToShow.get(hoursToShow.size() - 1).timeEpoch >= 3 * 3600) {
                            hoursToShow.add(futureHours.get(i));
                        }
                    }
                }
            } else {
                for (int i = 0; i < day.hour.size(); i++) {
                    if (i % 3 == 0) {
                        hoursToShow.add(day.hour.get(i));
                    }
                }
            }
            Collections.sort(hoursToShow, (h1, h2) -> Long.compare(h1.timeEpoch, h2.timeEpoch));
            rv.setAdapter(new FishingHourlyAdapter(hoursToShow));
        }

        private void populateTimestamp(View view) {
            TextView tvTimestamp = view.findViewById(R.id.tvDataTimestamp);
            SimpleDateFormat sdf = new SimpleDateFormat("'Данные от' dd.MM.yy - HH:mm", Locale.getDefault());
            tvTimestamp.setText(sdf.format(new Date()));
        }

        private String formatDate(long epoch) {
            Date date = new Date(epoch * 1000L);
            SimpleDateFormat sdf = new SimpleDateFormat("EEE - dd.MM.yy", new Locale("ru"));
            return sdf.format(date).substring(0, 1).toUpperCase() + sdf.format(date).substring(1);
        }

        private WeatherApiResponse.Hour getRepresentableHour(WeatherApiResponse.ForecastDay day, String timeZoneId) {
            if (isToday(day.date, timeZoneId)) {
                SimpleDateFormat hourSdf = new SimpleDateFormat("HH", Locale.getDefault());
                if (timeZoneId != null) hourSdf.setTimeZone(TimeZone.getTimeZone(timeZoneId));
                int currentHour = Integer.parseInt(hourSdf.format(new Date()));
                for (WeatherApiResponse.Hour hour : day.hour) {
                    int forecastHour = Integer.parseInt(hourSdf.format(new Date(hour.timeEpoch * 1000L)));
                    if (forecastHour >= currentHour) return hour;
                }
            }
            SimpleDateFormat hourSdf = new SimpleDateFormat("HH", Locale.getDefault());
            if (timeZoneId != null) hourSdf.setTimeZone(TimeZone.getTimeZone(timeZoneId));
            for (WeatherApiResponse.Hour hour : day.hour) {
                int forecastHour = Integer.parseInt(hourSdf.format(new Date(hour.timeEpoch * 1000L)));
                if (forecastHour >= 12) return hour;
            }
            return day.hour.get(day.hour.size() - 1);
        }

        private boolean isToday(String forecastDateString, String timeZoneId) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            if (timeZoneId != null) sdf.setTimeZone(TimeZone.getTimeZone(timeZoneId));
            String todayDateString = sdf.format(new Date());
            return forecastDateString.equals(todayDateString);
        }
    }

    private static class FishingHourlyAdapter extends RecyclerView.Adapter<FishingHourlyAdapter.ViewHolder> {
        private final List<WeatherApiResponse.Hour> hourlyData;

        FishingHourlyAdapter(List<WeatherApiResponse.Hour> data) {
            this.hourlyData = data;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_fishing_hourly, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            WeatherApiResponse.Hour hour = hourlyData.get(position);
            holder.tvTime.setText(new SimpleDateFormat("HH:00", Locale.getDefault()).format(new Date(hour.timeEpoch * 1000L)));
            holder.tvTemp.setText(String.format(Locale.getDefault(), "%.0f°C", hour.tempC));
            holder.tvWind.setText(String.format(Locale.getDefault(), "%.0f м/с-%s", hour.windKph / 3.6, hour.windDir));
            holder.tvPressure.setText(String.format(Locale.getDefault(), "%.0f мм", hour.pressureMb * 0.75));
            Glide.with(holder.itemView.getContext()).load("https:" + hour.condition.icon).into(holder.ivIcon);

            int score = (hour.tempC > 8 && hour.tempC < 20) ? 3 : 1;
            holder.llBiteIndicator.removeAllViews();

            holder.llBiteIndicator.setWeightSum(5.0f);

            for (int i = 0; i < 5; i++) {
                ImageView fishIcon = new ImageView(holder.itemView.getContext());
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1.0f);
                int marginHorizontal = (int) (2 * holder.itemView.getContext().getResources().getDisplayMetrics().density);
                params.setMargins(marginHorizontal, 0, marginHorizontal, 0);
                fishIcon.setLayoutParams(params);
                fishIcon.setImageResource(R.drawable.ic_fish_bite);
                fishIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                fishIcon.setColorFilter(Color.WHITE);
                fishIcon.setAlpha(i < score ? 1.0f : 0.4f);
                holder.llBiteIndicator.addView(fishIcon);
            }
        }

        @Override
        public int getItemCount() {
            return Math.min(hourlyData.size(), 8);
        }

        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvTime, tvTemp, tvWind, tvPressure;
            ImageView ivIcon;
            LinearLayout llBiteIndicator;
            ViewHolder(View view) {
                super(view);
                tvTime = view.findViewById(R.id.tvHourTime);
                tvTemp = view.findViewById(R.id.tvHourTemp);
                tvWind = view.findViewById(R.id.tvHourWind);
                tvPressure = view.findViewById(R.id.tvHourPressure);
                ivIcon = view.findViewById(R.id.ivHourIcon);
                llBiteIndicator = view.findViewById(R.id.llHourBiteIndicator);
            }
        }
    }
}