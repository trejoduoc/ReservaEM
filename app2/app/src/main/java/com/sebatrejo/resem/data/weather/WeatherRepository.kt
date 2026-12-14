package com.sebatrejo.resem.data.weather

fun interface WeatherSource {
    suspend fun getCurrentWeather(): CurrentWeather
}

class WeatherRepository(
    private val api: WeatherApi = WeatherApiFactory.create()
) : WeatherSource {
    override suspend fun getCurrentWeather(): CurrentWeather {
        val response = api.getCurrentWeather(
            latitude = -33.45,
            longitude = -70.66,
            current = "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m",
            timezone = "America/Santiago",
            windSpeedUnit = "kmh",
            precipitationUnit = "mm"
        )
        return requireNotNull(response.current) { "La respuesta no incluye condiciones actuales." }
            .toDomain()
    }
}