package com.flashden.kursachmobilebd;

import android.app.Application;
import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

public class MyApplication extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(updateBaseContextLocale(base));
    }

    private Context updateBaseContextLocale(Context context) {
        // Устанавливаем русский язык как язык по умолчанию для всего приложения
        String language = "ru";
        Locale locale = new Locale(language);
        Locale.setDefault(locale);

        Configuration configuration = context.getResources().getConfiguration();
        // Устанавливаем локаль для конфигурации
        configuration.setLocale(locale);
        // Создаем новый контекст с этой конфигурацией
        return context.createConfigurationContext(configuration);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // Этот метод вызывается при смене конфигурации, например, языка в системе.
        // Мы снова применяем нашу локаль, чтобы ее не сбросили системные настройки.
        updateBaseContextLocale(this);
    }
}