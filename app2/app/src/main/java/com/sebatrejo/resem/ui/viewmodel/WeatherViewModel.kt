package com.sebatrejo.resem.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sebatrejo.resem.data.weather.CurrentWeather
import com.sebatrejo.resem.data.weather.WeatherRepository
import com.sebatrejo.resem.data.weather.WeatherSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface WeatherUiState {
    data object Loading : WeatherUiState
    data class Loaded(val weather: CurrentWeather) : WeatherUiState
    data object Error : WeatherUiState
}

class WeatherViewModel(
    private val repository: WeatherSource = WeatherRepository()
) : ViewModel() {
    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val state: StateFlow<WeatherUiState> = _state

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = WeatherUiState.Loading
            _state.value = try {
                WeatherUiState.Loaded(repository.getCurrentWeather())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                WeatherUiState.Error
            }
        }
    }
}