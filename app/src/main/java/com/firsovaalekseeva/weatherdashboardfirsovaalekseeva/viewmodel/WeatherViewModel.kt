package com.firsovaalekseeva.weatherdashboardfirsovaalekseeva.viewmodel
import kotlinx.coroutines.async
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.firsovaalekseeva.weatherdashboardfirsovaalekseeva.data.WeatherData
import com.firsovaalekseeva.weatherdashboardfirsovaalekseeva.data.WeatherRepository
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch

class WeatherViewModel: ViewModel()  {
    private fun startAutoRefresh(){
        viewModelScope.launch {
            flow {
                while (true){
                    delay(1000)
                    emit(Unit)
                }
            }.collect{
                loadWeatherData()
            }
        }
    }
    private val repository=WeatherRepository()
    private val _weatherState = MutableStateFlow(WeatherData())
    val weatherState: StateFlow<WeatherData> = _weatherState.asStateFlow()
    init{
        loadWeatherData()
        startAutoRefresh()
        // viewModelScope автоматически отменит корутину при onCleared()
    }

    fun toggleErrorSimulation(){
        repository.togleErrorSimulation()
    }
    fun loadWeatherData(){
        viewModelScope.launch {
            _weatherState.value = _weatherState.value.copy(
                isLoading = true,
                error = null,
                loadingProgress = "Запуск загрузки..."
            )
            try {
                coroutineScope { //  Создаём scope, который НЕ отменяет родителя при ошибке ←
                    _weatherState.value = _weatherState.value.copy(
                        loadingProgress = "Загружаем температуру, влажность, скорость ветра..."
                    )
                    val tempDeferred = async { repository.fetchTemperature() }
                    val humDeferred = async { repository.fetchHumidity() }
                    val windDeferred = async { repository.fetchWindSpeed() }
                    val temperature = tempDeferred.await()
                    val humidity = humDeferred.await()
                    val windSpeed = windDeferred.await()

                    _weatherState.value = _weatherState.value.copy(
                        loadingProgress = "Вычисление индекса погоды..."
                    )
                    val weatherIndex = repository.calculateWeatherIndex(
                        temperature,
                        humidity,
                        windSpeed
                    )
                    _weatherState.value = WeatherData(
                        temperature = temperature,
                        humidity = humidity,
                        windSpeed = windSpeed,
                        weatherIndex = weatherIndex,
                        isLoading = false,
                        error = null,
                        loadingProgress = "Загрузка завершена!"
                    )
                }
            } catch (e: Exception) {
            _weatherState.value = _weatherState.value.copy(
                isLoading = false,
                error = "Ошибка загрузки: ${e.message}",
                loadingProgress = ""
            )
        }
        }
    }

}