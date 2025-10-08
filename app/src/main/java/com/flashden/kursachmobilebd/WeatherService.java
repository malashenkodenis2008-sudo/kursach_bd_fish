package com.flashden.kursachmobilebd;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface WeatherService {

    String BASE_URL = "https://api.weatherapi.com/v1/";


    @GET("forecast.json")
    Call<WeatherApiResponse> getForecast(
            @Query("key") String apiKey,
            @Query("q") String location,
            @Query("days") int days,
            @Query("lang") String lang
    );
}