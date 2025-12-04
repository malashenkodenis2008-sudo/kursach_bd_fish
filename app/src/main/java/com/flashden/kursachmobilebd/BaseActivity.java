package com.flashden.kursachmobilebd;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

public class BaseActivity extends AppCompatActivity {

    private View noInternetView;
    private ConnectivityManager connectivityManager;
    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean isNetworkAvailable = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public void setContentView(int layoutResID) {
        // Оборачиваем layout активности в FrameLayout, чтобы сверху наложить view ошибки
        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        // Надуваем основной контент активности
        View activityContent = getLayoutInflater().inflate(layoutResID, rootLayout, false);
        rootLayout.addView(activityContent);

        // Надуваем view "Нет интернета"
        noInternetView = getLayoutInflater().inflate(R.layout.view_no_internet, rootLayout, false);
        noInternetView.setVisibility(View.GONE); // Скрыто по умолчанию
        rootLayout.addView(noInternetView);

        super.setContentView(rootLayout);

        setupNetworkMonitoring();
    }

    @Override
    public void setContentView(View view) {
        // Перегрузка для случаев, когда передается View (например, в SmartCameraActivity может использоваться binding)
        FrameLayout rootLayout = new FrameLayout(this);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        rootLayout.addView(view);

        noInternetView = getLayoutInflater().inflate(R.layout.view_no_internet, rootLayout, false);
        noInternetView.setVisibility(View.GONE);
        rootLayout.addView(noInternetView);

        super.setContentView(rootLayout);

        setupNetworkMonitoring();
    }

    private void setupNetworkMonitoring() {
        connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);

        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                runOnUiThread(() -> {
                    isNetworkAvailable = true;
                    hideNoInternetScreen();
                });
            }

            @Override
            public void onLost(@NonNull Network network) {
                runOnUiThread(() -> {
                    isNetworkAvailable = false;
                    showNoInternetScreen();
                });
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerNetworkCallback();
        // Принудительная проверка при возврате в приложение
        if (!isInternetAvailable()) {
            showNoInternetScreen();
        } else {
            hideNoInternetScreen();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        unregisterNetworkCallback();
    }

    private void registerNetworkCallback() {
        try {
            NetworkRequest.Builder builder = new NetworkRequest.Builder();
            builder.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
            connectivityManager.registerNetworkCallback(builder.build(), networkCallback);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void unregisterNetworkCallback() {
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showNoInternetScreen() {
        if (noInternetView != null) {
            noInternetView.setVisibility(View.VISIBLE);
        }
    }

    private void hideNoInternetScreen() {
        if (noInternetView != null) {
            noInternetView.setVisibility(View.GONE);
        }
    }

    // Вспомогательный метод для мгновенной проверки
    private boolean isInternetAvailable() {
        Network activeNetwork = connectivityManager.getActiveNetwork();
        if (activeNetwork == null) return false;
        NetworkCapabilities capabilities = connectivityManager.getNetworkCapabilities(activeNetwork);
        return capabilities != null &&
                (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }
}