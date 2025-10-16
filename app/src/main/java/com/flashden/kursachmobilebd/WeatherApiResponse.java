package com.flashden.kursachmobilebd;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class WeatherApiResponse implements Serializable {

    public Location location;
    public Current current;
    public Forecast forecast;

    public static class Location implements Serializable {
        public String name;
        public String region;
        @SerializedName("localtime_epoch")
        public long localtimeEpoch;

        // <<< ВОТ ЭТУ СТРОКУ НУЖНО ДОБАВИТЬ
        @SerializedName("tz_id")
        public String tzId;
    }

    // ... остальной код класса без изменений ...

    public static class Current implements Serializable {
        @SerializedName("temp_c")
        public float tempC;
        public Condition condition;
        @SerializedName("is_day")
        public int isDay;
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

    public static class Condition implements Serializable {
        public String text;
        public String icon;
    }

    public static class Forecast implements Serializable {
        public List<ForecastDay> forecastday;
    }

    public static class ForecastDay implements Serializable {
        public String date;
        @SerializedName("date_epoch")
        public long dateEpoch;
        public Day day;
        public Astro astro;
        public List<Hour> hour;
    }

    public static class Day implements Serializable {
        @SerializedName("maxtemp_c")
        public float maxtempC;
        @SerializedName("mintemp_c")
        public float mintempC;
        public Condition condition;
        public double avghumidity;
        @SerializedName("daily_chance_of_rain")
        public int dailyChanceOfRain;
    }

    public static class Astro implements Serializable {
        public String sunrise;
        public String sunset;
        public String moonrise;
        public String moonset;
        public String moon_phase;
        public String moon_illumination;
    }

    public static class Hour implements Serializable {
        @SerializedName("time_epoch")
        public long timeEpoch;
        @SerializedName("temp_c")
        public float tempC;
        public Condition condition;
        @SerializedName("wind_kph")
        public float windKph;
        @SerializedName("wind_dir")
        public String windDir;
        @SerializedName("pressure_mb")
        public float pressureMb;
        public int cloud;
    }
}