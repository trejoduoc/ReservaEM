package com.sebatrejo.resem.data.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class WeatherModelsTest {
    @Test
    fun currentWeatherDtoMapsApiValuesToDomainModel() {
        val weather = CurrentWeatherDto(
            temperatureC = 18.4,
            apparentTemperatureC = 17.1,
            relativeHumidity = 62,
            precipitationMm = 0.2,
            windSpeedKmh = 9.0,
            weatherCode = 3,
            time = "2026-12-02T09:00"
        ).toDomain()

        assertEquals(18.4, weather.temperatureC, 0.0)
        assertEquals(17.1, weather.apparentTemperatureC, 0.0)
        assertEquals(62, weather.relativeHumidity)
        assertEquals(0.2, weather.precipitationMm, 0.0)
        assertEquals(9.0, weather.windSpeedKmh, 0.0)
        assertEquals(3, weather.weatherCode)
        assertEquals("2026-12-02T09:00", weather.time)
    }

    @Test
    fun currentWeatherDtoRequiresTemperature() {
        assertThrows(IllegalArgumentException::class.java) {
            CurrentWeatherDto().toDomain()
        }
    }

    @Test
    fun weatherCodeMapsRainAndHandlesUnknownCodes() {
        assertEquals("Lluvia", weatherDescription(63))
        assertEquals("Tormenta eléctrica con granizo", weatherDescription(96))
        assertEquals("Condiciones no disponibles", weatherDescription(999))
    }
}