package com.sebatrejo.resem.data.weather

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherRepositoryTest {
    @Test
    fun requestsSantiagoWeatherAndMapsTheCurrentConditions() = runBlocking {
        val api = FakeWeatherApi(
            WeatherResponseDto(
                CurrentWeatherDto(
                    temperatureC = 20.0,
                    apparentTemperatureC = 19.0,
                    relativeHumidity = 55,
                    precipitationMm = 0.1,
                    windSpeedKmh = 8.0,
                    weatherCode = 2,
                    time = "2026-12-14T10:00"
                )
            )
        )

        val weather = WeatherRepository(api).getCurrentWeather()

        assertEquals(-33.45, api.latitude!!, 0.0)
        assertEquals(-70.66, api.longitude!!, 0.0)
        assertEquals("America/Santiago", api.timezone)
        assertEquals("kmh", api.windSpeedUnit)
        assertEquals("mm", api.precipitationUnit)
        assertEquals(20.0, weather.temperatureC, 0.0)
        assertEquals(55, weather.relativeHumidity)
        assertEquals("2026-12-14T10:00", weather.time)
    }

    @Test
    fun rejectsWeatherResponseWithoutCurrentConditions() {
        val repository = WeatherRepository(FakeWeatherApi(WeatherResponseDto(current = null)))
        val error = runBlocking {
            runCatching { repository.getCurrentWeather() }.exceptionOrNull()
        }

        assertEquals(IllegalArgumentException::class.java, error?.javaClass)
    }

    private class FakeWeatherApi(private val response: WeatherResponseDto) : WeatherApi {
        var latitude: Double? = null
        var longitude: Double? = null
        var timezone: String? = null
        var windSpeedUnit: String? = null
        var precipitationUnit: String? = null

        override suspend fun getCurrentWeather(
            latitude: Double,
            longitude: Double,
            current: String,
            timezone: String,
            windSpeedUnit: String,
            precipitationUnit: String
        ): WeatherResponseDto {
            this.latitude = latitude
            this.longitude = longitude
            this.timezone = timezone
            this.windSpeedUnit = windSpeedUnit
            this.precipitationUnit = precipitationUnit
            return response
        }
    }
}