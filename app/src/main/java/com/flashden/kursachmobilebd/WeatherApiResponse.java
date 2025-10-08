package com.flashden.kursachmobilebd;

import com.google.gson.annotations.SerializedName;
import java.util.List;

// Этот класс описывает всю структуру ответа от погодного API
public class WeatherApiResponse {

    public Location location;
    public Current current;
    public Forecast forecast;

    public static class Location {
        public String name;
        @SerializedName("localtime_epoch")
        public long localtimeEpoch;
    }

    public static class Current {
        @SerializedName("temp_c")
        public float tempC;
        public Condition condition;

        // =======================================================
        //     ВОТ ОНО! ЭТО ПОЛЕ, КОТОРОГО НЕ ХВАТАЛО.
        // =======================================================
        @SerializedName("is_day")
        public int isDay; // 1 - день, 0 - ночь

        @SerializedName("wind_kph")
        public float windKph;
        @SerializedName("wind_dir")
        public String windDir;
        @SerializedName("pressure_mb")
        public float pressureMb;
        public int humidity;
        public int cloud;
        @SerializedName("feelslike_c")
        public float feelslikeC;
        @SerializedName("vis_km")
        public float visKm;
        public float uv;
    }

    public static class Condition {
        public String text;
        public String icon;
    }

    public static class Forecast {
        public List<ForecastDay> forecastday;
    }

    public static class ForecastDay {
        @SerializedName("date_epoch")
        public long dateEpoch;
        public Day day;
        public Astro astro;
        public List<Hour> hour;
    }

    public static class Day {
        @SerializedName("maxtemp_c")
        public float maxtempC;
        @SerializedName("mintemp_c")
        public float mintempC;
        public Condition condition;
    }

    public static class Astro {
        public String sunrise;
        public String sunset;
        public String moonrise;
        public String moonset;
    }

    public static class Hour {
        @SerializedName("time_epoch")
        public long timeEpoch;
        @SerializedName("temp_c")
        public float tempC;
        public Condition condition;
    }
}