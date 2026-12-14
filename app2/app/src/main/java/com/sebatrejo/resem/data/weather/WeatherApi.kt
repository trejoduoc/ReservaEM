package com.sebatrejo.resem.data.weather

import com.sebatrejo.resem.data.network.ApiHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String,
        @Query("timezone") timezone: String,
        @Query("wind_speed_unit") windSpeedUnit: String,
        @Query("precipitation_unit") precipitationUnit: String
    ): WeatherResponseDto
}

object WeatherApiFactory {
    fun create(baseUrl: String = "https://api.open-meteo.com/"): WeatherApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(ApiHttpClient.publicClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(WeatherApi::class.java)
}