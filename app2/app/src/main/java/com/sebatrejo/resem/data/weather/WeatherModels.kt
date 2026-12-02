package com.sebatrejo.resem.data.weather

import com.google.gson.annotations.SerializedName

data class WeatherResponseDto(
    @SerializedName("current") val current: CurrentWeatherDto? = null
)

data class CurrentWeatherDto(
    @SerializedName("temperature_2m") val temperatureC: Double? = null,
    @SerializedName("apparent_temperature") val apparentTemperatureC: Double? = null,
    @SerializedName("relative_humidity_2m") val relativeHumidity: Int? = null,
    @SerializedName("precipitation") val precipitationMm: Double? = null,
    @SerializedName("wind_speed_10m") val windSpeedKmh: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int? = null,
    @SerializedName("time") val time: String? = null
)

data class CurrentWeather(
    val temperatureC: Double,
    val apparentTemperatureC: Double,
    val relativeHumidity: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val time: String
)

fun CurrentWeatherDto.toDomain(): CurrentWeather {
    val temperature = requireNotNull(temperatureC) { "La respuesta no incluye temperatura." }
    return CurrentWeather(
        temperatureC = temperature,
        apparentTemperatureC = apparentTemperatureC ?: temperature,
        relativeHumidity = relativeHumidity ?: 0,
        precipitationMm = precipitationMm ?: 0.0,
        windSpeedKmh = windSpeedKmh ?: 0.0,
        weatherCode = weatherCode ?: -1,
        time = time.orEmpty()
    )
}

fun weatherDescription(code: Int): String = when (code) {
    0 -> "Cielo despejado"
    1 -> "Mayormente despejado"
    2 -> "Parcialmente nublado"
    3 -> "Nublado"
    45, 48 -> "Neblina"
    51, 53, 55 -> "Llovizna"
    56, 57 -> "Llovizna engelante"
    61, 63, 65 -> "Lluvia"
    66, 67 -> "Lluvia engelante"
    71, 73, 75 -> "Nieve"
    77 -> "Granos de nieve"
    80, 81, 82 -> "Chubascos"
    85, 86 -> "Chubascos de nieve"
    95 -> "Tormenta eléctrica"
    96, 99 -> "Tormenta eléctrica con granizo"
    else -> "Condiciones no disponibles"
}