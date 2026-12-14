package com.sebatrejo.resem.ui.viewmodel

import com.sebatrejo.resem.data.weather.CurrentWeather
import com.sebatrejo.resem.data.weather.WeatherSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherViewModelTest {
    @get:org.junit.Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadsWeatherAndRefreshesIntoErrorStateOnNetworkFailure() = runTest(mainDispatcherRule.dispatcher) {
        val source = FakeWeatherSource()
        val viewModel = WeatherViewModel(source)

        assertSame(WeatherUiState.Loading, viewModel.state.value)
        advanceUntilIdle()
        val loaded = viewModel.state.value as WeatherUiState.Loaded
        assertEquals(18.0, loaded.weather.temperatureC, 0.0)
        assertEquals(1, source.calls)

        source.failure = IOException("offline")
        viewModel.refresh()
        advanceUntilIdle()

        assertSame(WeatherUiState.Error, viewModel.state.value)
        assertEquals(2, source.calls)
    }

    @Test
    fun refreshCanRecoverFromAnEarlierError() = runTest(mainDispatcherRule.dispatcher) {
        val source = FakeWeatherSource().apply { failure = IOException("offline") }
        val viewModel = WeatherViewModel(source)
        advanceUntilIdle()
        assertSame(WeatherUiState.Error, viewModel.state.value)

        source.failure = null
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(WeatherUiState.Loaded(source.weather), viewModel.state.value)
    }

    @Test
    fun cancellationIsNotConvertedIntoAUserVisibleWeatherError() = runTest(mainDispatcherRule.dispatcher) {
        val source = FakeWeatherSource().apply { failure = CancellationException("cancelled") }
        val viewModel = WeatherViewModel(source)

        advanceUntilIdle()

        assertSame(WeatherUiState.Loading, viewModel.state.value)
    }

    private class FakeWeatherSource : WeatherSource {
        val weather = CurrentWeather(18.0, 17.0, 60, 0.0, 5.0, 1, "2026-12-14T10:00")
        var failure: Exception? = null
        var calls = 0

        override suspend fun getCurrentWeather(): CurrentWeather {
            calls++
            failure?.let { throw it }
            return weather
        }
    }
}