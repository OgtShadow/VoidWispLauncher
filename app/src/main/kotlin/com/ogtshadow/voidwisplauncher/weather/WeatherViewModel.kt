package com.ogtshadow.voidwisplauncher.weather

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.CancellationSignal
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONException

enum class WeatherError {
    NO_FAVORITES,
    OFFLINE_NO_CACHE,
    LOCATION_PERMISSION,
    LOCATION_UNAVAILABLE,
    SERVICE_UNAVAILABLE,
    STORAGE_ERROR
}

sealed interface WeatherResult {
    data object Loading : WeatherResult
    data class Available(
        val locationName: String?,
        val forecast: WeatherForecast,
        val cached: Boolean
    ) : WeatherResult
    data class Error(val reason: WeatherError) : WeatherResult
}

data class WeatherUiState(
    val widget: WeatherResult = WeatherResult.Loading,
    val screen: WeatherResult = WeatherResult.Loading,
    val favorites: List<WeatherLocation> = emptyList(),
    val selectedLocationId: String? = null,
    val searchResults: List<WeatherLocation> = emptyList(),
    val searchLoading: Boolean = false,
    val searchError: Boolean = false,
    val storageError: Boolean = false
)

internal fun offlineWeather(stored: StoredWeather): WeatherResult {
    val first = stored.locations.firstOrNull()
        ?: return WeatherResult.Error(WeatherError.NO_FAVORITES)
    val forecast = stored.cachedForecasts[first.id]
        ?: return WeatherResult.Error(WeatherError.OFFLINE_NO_CACHE)
    return WeatherResult.Available(first.name, forecast, cached = true)
}

internal suspend fun fallbackWeather(
    locations: List<WeatherLocation>,
    fetchForecast: suspend (WeatherLocation) -> WeatherForecast
): WeatherResult {
    val first = locations.firstOrNull()
        ?: return WeatherResult.Error(WeatherError.LOCATION_UNAVAILABLE)
    return WeatherResult.Available(first.name, fetchForecast(first), cached = false)
}

internal suspend fun <T : Any> firstAvailableLocation(
    providers: List<String>,
    request: suspend (String) -> T?
): T? {
    for (provider in providers) {
        val location = withTimeoutOrNull(15_000) { request(provider) }
        if (location != null) return location
    }
    return null
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val _state = MutableStateFlow(WeatherUiState())
    val state = _state.asStateFlow()
    private var widgetJob: Job? = null
    private var screenJob: Job? = null
    private var searchJob: Job? = null

    fun refreshCurrent() {
        widgetJob?.cancel()
        widgetJob = viewModelScope.launch {
            _state.update {
                it.copy(
                    widget = WeatherResult.Loading,
                    screen = if (it.selectedLocationId == null) WeatherResult.Loading else it.screen
                )
            }
            val stored = try {
                repository.load()
            } catch (exception: IOException) {
                publishCurrent(WeatherResult.Error(WeatherError.STORAGE_ERROR))
                return@launch
            } catch (exception: JSONException) {
                publishCurrent(WeatherResult.Error(WeatherError.STORAGE_ERROR))
                return@launch
            }
            _state.update { it.copy(favorites = stored.locations, storageError = false) }
            val result = try {
                if (!hasInternet()) {
                    offlineWeather(stored)
                } else if (!hasLocationPermission()) {
                    WeatherResult.Error(WeatherError.LOCATION_PERMISSION)
                } else {
                    val location = currentLocation()
                    if (location == null) {
                        if (hasInternet()) {
                            fallbackWeather(stored.locations) {
                                repository.fetchForecast(it, cache = true)
                            }
                        } else {
                            offlineWeather(stored)
                        }
                    } else {
                        WeatherResult.Available(
                            locationName = null,
                            forecast = repository.fetchForecast(location, cache = false),
                            cached = false
                        )
                    }
                }
            } catch (exception: IOException) {
                if (hasInternet()) WeatherResult.Error(WeatherError.SERVICE_UNAVAILABLE)
                else offlineWeather(stored)
            } catch (exception: JSONException) {
                WeatherResult.Error(WeatherError.STORAGE_ERROR)
            } catch (exception: SecurityException) {
                WeatherResult.Error(WeatherError.LOCATION_PERMISSION)
            }
            publishCurrent(result)
        }
    }

    private fun publishCurrent(result: WeatherResult) {
        _state.update {
            it.copy(widget = result, screen = if (it.selectedLocationId == null) result else it.screen)
        }
    }

    fun selectCurrent() {
        screenJob?.cancel()
        _state.update { it.copy(selectedLocationId = null, screen = it.widget) }
        refreshCurrent()
    }

    fun selectFavorite(location: WeatherLocation) {
        screenJob?.cancel()
        _state.update {
            it.copy(selectedLocationId = location.id, screen = WeatherResult.Loading)
        }
        screenJob = viewModelScope.launch {
            val result = try {
                val stored = repository.load()
                if (hasInternet()) {
                    WeatherResult.Available(
                        location.name,
                        repository.fetchForecast(location, cache = true),
                        cached = false
                    )
                } else {
                    stored.cachedForecasts[location.id]?.let {
                        WeatherResult.Available(location.name, it, cached = true)
                    } ?: WeatherResult.Error(WeatherError.OFFLINE_NO_CACHE)
                }
            } catch (exception: IOException) {
                WeatherResult.Error(WeatherError.SERVICE_UNAVAILABLE)
            } catch (exception: JSONException) {
                WeatherResult.Error(WeatherError.STORAGE_ERROR)
            }
            _state.update { current ->
                if (current.selectedLocationId == location.id) current.copy(screen = result) else current
            }
        }
    }

    fun search(query: String) {
        searchJob?.cancel()
        if (query.trim().length < 2) {
            _state.update { it.copy(searchResults = emptyList(), searchLoading = false, searchError = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _state.update { it.copy(searchLoading = true, searchError = false) }
            try {
                val results = repository.searchLocations(query.trim())
                _state.update { it.copy(searchResults = results, searchLoading = false) }
            } catch (exception: IOException) {
                _state.update { it.copy(searchResults = emptyList(), searchLoading = false, searchError = true) }
            } catch (exception: JSONException) {
                _state.update { it.copy(searchResults = emptyList(), searchLoading = false, searchError = true) }
            }
        }
    }

    fun addFavorite(location: WeatherLocation) {
        viewModelScope.launch {
            try {
                repository.addLocation(location)
                val favorites = repository.load().locations
                _state.update { it.copy(favorites = favorites, storageError = false) }
                selectFavorite(location)
                refreshCurrent()
            } catch (exception: IOException) {
                _state.update { it.copy(storageError = true) }
            } catch (exception: JSONException) {
                _state.update { it.copy(storageError = true) }
            }
        }
    }

    fun removeFavorite(location: WeatherLocation) {
        if (_state.value.selectedLocationId == location.id) screenJob?.cancel()
        viewModelScope.launch {
            try {
                repository.removeLocation(location.id)
                val favorites = repository.load().locations
                _state.update { it.copy(favorites = favorites, storageError = false) }
                if (_state.value.selectedLocationId == location.id) {
                    selectCurrent()
                } else {
                    refreshCurrent()
                }
            } catch (exception: IOException) {
                _state.update { it.copy(storageError = true) }
            } catch (exception: JSONException) {
                _state.update { it.copy(storageError = true) }
            }
        }
    }

    private fun hasInternet(): Boolean {
        val manager = getApplication<Application>().getSystemService(ConnectivityManager::class.java)
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun hasLocationPermission(): Boolean =
        getApplication<Application>().checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private suspend fun currentLocation(): WeatherLocation? {
        val application = getApplication<Application>()
        val manager = application.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
            .filter { manager.hasProvider(it) && manager.isProviderEnabled(it) }
        val location = firstAvailableLocation<Location>(providers) { provider ->
            suspendCancellableCoroutine { continuation ->
                val cancellation = CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                manager.getCurrentLocation(
                    provider,
                    cancellation,
                    application.mainExecutor
                ) { result ->
                    if (continuation.isActive) {
                        continuation.resume(result)
                    }
                }
            }
        }
        return location?.let { WeatherLocation("current", "", it.latitude, it.longitude) }
    }
}
