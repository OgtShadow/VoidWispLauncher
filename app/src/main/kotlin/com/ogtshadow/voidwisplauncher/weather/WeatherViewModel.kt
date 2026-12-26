package com.ogtshadow.voidwisplauncher.weather

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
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
        val cached: Boolean,
        val refreshError: WeatherError? = null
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
    val storageError: Boolean = false,
    val locationNameEnabled: Boolean = false,
    val locationNameError: Boolean = false
)

/** Tak długo zapisana prognoza bieżącej lokalizacji jest lepsza niż pogoda z innego miejsca. */
internal val currentWeatherBackupMaxAge: Duration = Duration.ofHours(12)

/** Zapisana prognoza bieżącej lokalizacji, o ile nie jest starsza niż [currentWeatherBackupMaxAge]. */
internal fun recentCurrentWeather(stored: StoredWeather, now: Instant): WeatherResult.Available? =
    cachedCurrentWeather(stored, now)?.takeIf {
        now.toEpochMilli() - it.forecast.updatedAtMillis <= currentWeatherBackupMaxAge.toMillis()
    }

/**
 * Pogoda z pamięci, gdy nie ma internetu: świeży zapis bieżącej lokalizacji, potem pierwsza
 * ulubiona, a na końcu stary zapis bieżącej lokalizacji — lepszy niż sam błąd, bo ma podany czas.
 */
internal fun offlineWeather(stored: StoredWeather, now: Instant): WeatherResult =
    recentCurrentWeather(stored, now)
        ?: firstFavoriteCachedWeather(stored, now)
        ?: cachedCurrentWeather(stored, now)
        ?: WeatherResult.Error(
            if (stored.locations.isEmpty()) WeatherError.NO_FAVORITES else WeatherError.OFFLINE_NO_CACHE
        )

/**
 * Pogoda, gdy jest internet, ale nie ma lokalizacji telefonu ([reason]: brak zgody albo nie udało
 * się jej ustalić). Do pierwszej ulubionej przechodzimy dopiero bez świeżego zapisu bieżącej
 * lokalizacji; [onCached] dostaje jej zapisaną prognozę, zanim przyjdzie nowa.
 */
internal suspend fun weatherWithoutLocation(
    stored: StoredWeather,
    now: Instant,
    reason: WeatherError,
    onCached: (WeatherResult.Available) -> Unit,
    fetchForecast: suspend (WeatherLocation) -> WeatherForecast
): WeatherResult {
    recentCurrentWeather(stored, now)?.let { return it.copy(refreshError = reason) }
    if (stored.locations.isEmpty()) {
        return weatherWithRefreshError(cachedCurrentWeather(stored, now), reason)
    }
    firstFavoriteCachedWeather(stored, now)?.let(onCached)
    return fallbackWeather(stored.locations, fetchForecast)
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
    timeoutMillis: Long = 12_000,
    request: suspend (String) -> T?
): T? = coroutineScope {
    if (providers.isEmpty()) return@coroutineScope null
    val results = Channel<T?>(providers.size)
    val jobs = providers.map { provider ->
        launch { results.send(request(provider)) }
    }
    try {
        withTimeoutOrNull(timeoutMillis) {
            repeat(providers.size) {
                val location = results.receive()
                if (location != null) return@withTimeoutOrNull location
            }
            null
        }
    } finally {
        jobs.forEach { it.cancel() }
        results.close()
    }
}

internal fun cachedCurrentWeather(stored: StoredWeather, now: Instant): WeatherResult.Available? =
    stored.cachedForecasts[CURRENT_LOCATION_ID]?.let {
        WeatherResult.Available(
            if (stored.locationNameEnabled) stored.currentLocationName else null,
            it.asOf(now),
            cached = true
        )
    }

/** Zapisana prognoza pierwszej ulubionej lokalizacji, jeśli jest w cache. */
internal fun firstFavoriteCachedWeather(stored: StoredWeather, now: Instant): WeatherResult.Available? {
    val favorite = stored.locations.firstOrNull() ?: return null
    return stored.cachedForecasts[favorite.id]?.let {
        WeatherResult.Available(favorite.name, it.asOf(now), cached = true)
    }
}

/**
 * Bez zgody na lokalizację pokazujemy pierwszą ulubioną zamiast samego błędu, ale zostawiamy
 * informację o brakującej zgodzie, żeby ekran pogody nadal mógł o nią poprosić.
 */
internal fun withLocationPermissionNotice(result: WeatherResult): WeatherResult =
    (result as? WeatherResult.Available)?.copy(refreshError = WeatherError.LOCATION_PERMISSION) ?: result

internal fun weatherWithRefreshError(
    previous: WeatherResult.Available?,
    error: WeatherError
): WeatherResult = previous?.copy(cached = true, refreshError = error) ?: WeatherResult.Error(error)

/**
 * Wspólna obsługa błędów magazynu pogody: DataStore rzuca [IOException], a zapisany JSON —
 * [JSONException]. Obie oznaczają to samo dla UI (błąd zapisu/odczytu), więc trafiają do [onError].
 */
internal inline fun <T> handleStorageErrors(onError: () -> T, block: () -> T): T =
    try {
        block()
    } catch (exception: IOException) {
        onError()
    } catch (exception: JSONException) {
        onError()
    }

private val forecastFreshness: Duration = Duration.ofMinutes(10)
private val unmarkedForecastAge: Duration = Duration.ofHours(1)

/**
 * Czy powrót na ekran główny ma pobrać pogodę. Usługa i tak zmienia dane co kwadrans, a powrotów
 * bywa kilkadziesiąt dziennie, więc świeża prognoza wystarcza na [forecastFreshness].
 */
internal fun needsWeatherRefresh(
    shown: WeatherResult,
    hasLocationPermission: Boolean,
    now: Instant
): Boolean {
    if (shown !is WeatherResult.Available || shown.cached) return true
    val waitsForPermission = shown.refreshError == WeatherError.LOCATION_PERMISSION
    if (shown.refreshError != null && !waitsForPermission) return true
    if (waitsForPermission && hasLocationPermission) return true
    val age = now.toEpochMilli() - shown.forecast.updatedAtMillis
    return age !in 0 until forecastFreshness.toMillis()
}

/** Na czas odświeżania oznacza prognozę jako zapisaną dopiero, gdy naprawdę jest stara. */
internal fun whileRefreshing(shown: WeatherResult, now: Instant): WeatherResult {
    if (shown !is WeatherResult.Available) return WeatherResult.Loading
    val isOld = now.toEpochMilli() - shown.forecast.updatedAtMillis >= unmarkedForecastAge.toMillis()
    return if (isOld) shown.copy(cached = true) else shown
}

internal fun isRecentLocation(locationElapsedNanos: Long, nowElapsedNanos: Long): Boolean {
    val age = nowElapsedNanos - locationElapsedNanos
    return locationElapsedNanos > 0 && age >= 0 && age <= 5 * 60 * 1_000_000_000L
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WeatherRepository(application)
    private val _state = MutableStateFlow(WeatherUiState())
    val state = _state.asStateFlow()
    private var widgetJob: Job? = null
    private var screenJob: Job? = null
    private var searchJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCleared() = stopNetworkUpdates()

    /**
     * Pilnuje sieci tylko wtedy, gdy launcher jest widoczny (wołane z `MainActivity.onStart`).
     * Powrót internetu w tle obsłuży zwykłe odświeżenie przy wejściu na ekran główny.
     */
    fun startNetworkUpdates() {
        if (networkCallback != null) return
        val watch = ConnectionWatch(online = hasInternet())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (watch.update(capabilities.hasWorkingInternet())) onInternetReturned()
            }

            override fun onLost(network: Network) {
                watch.update(isOnline = false)
            }
        }
        connectivityManager.registerDefaultNetworkCallback(callback, Handler(Looper.getMainLooper()))
        networkCallback = callback
    }

    /** Wołane z `MainActivity.onStop`. */
    fun stopNetworkUpdates() {
        networkCallback?.let(connectivityManager::unregisterNetworkCallback)
        networkCallback = null
    }

    /** Świeża prognoza zostaje; zaczęte bez internetu pobieranie zaczyna się od nowa. */
    private fun onInternetReturned() {
        val state = _state.value
        val now = Instant.now()
        if (needsWeatherRefresh(state.widget, hasLocationPermission(), now)) {
            refreshCurrent(force = true)
        }
        val selected = state.favorites.firstOrNull { it.id == state.selectedLocationId } ?: return
        if (needsWeatherRefresh(state.screen, hasLocationPermission(), now)) loadFavorite(selected)
    }

    fun refreshCurrent(force: Boolean = false) {
        if (!force) {
            if (widgetJob?.isActive == true) return
            if (!needsWeatherRefresh(_state.value.widget, hasLocationPermission(), Instant.now())) return
        }
        widgetJob?.cancel()
        widgetJob = viewModelScope.launch {
            val now = Instant.now()
            _state.update {
                it.copy(
                    widget = whileRefreshing(it.widget, now),
                    screen = if (it.selectedLocationId == null) {
                        whileRefreshing(it.screen, now)
                    } else it.screen
                )
            }
            val stored = handleStorageErrors(
                onError = {
                    publishCurrent(WeatherResult.Error(WeatherError.STORAGE_ERROR))
                    return@launch
                }
            ) { repository.load() }
            _state.update {
                it.copy(
                    favorites = stored.locations,
                    storageError = false,
                    locationNameEnabled = stored.locationNameEnabled
                )
            }
            var cached: WeatherResult.Available? = null
            val result = try {
                if (!hasInternet()) {
                    offlineWeather(stored, now)
                } else if (!hasLocationPermission()) {
                    withLocationPermissionNotice(
                        weatherWithoutLocation(
                            stored = stored,
                            now = now,
                            reason = WeatherError.LOCATION_PERMISSION,
                            onCached = {
                                cached = it
                                publishCached(withLocationPermissionNotice(it))
                            },
                            fetchForecast = { repository.fetchForecast(it, cache = true) }
                        )
                    )
                } else {
                    cached = cachedCurrentWeather(stored, now)
                    cached?.let(::publishCached)
                    val location = currentLocation()
                    if (location == null) {
                        _state.update { it.copy(locationNameError = false) }
                        if (hasInternet()) {
                            weatherWithoutLocation(
                                stored = stored,
                                now = now,
                                reason = WeatherError.LOCATION_UNAVAILABLE,
                                onCached = {
                                    cached = it
                                    publishCached(it)
                                },
                                fetchForecast = { repository.fetchForecast(it, cache = true) }
                            )
                        } else {
                            offlineWeather(stored, now)
                        }
                    } else {
                        coroutineScope {
                            val nameJob = if (stored.locationNameEnabled) {
                                async { currentLocationName(location) }
                            } else null
                            val forecast = repository.fetchForecast(location, cache = true)
                            val available = WeatherResult.Available(null, forecast, cached = false)
                            publishCurrent(available)
                            val name = nameJob?.await()
                            _state.update {
                                it.copy(locationNameError = nameJob != null && name == null)
                            }
                            if (name != null) {
                                handleStorageErrors(onError = ::showStorageError) {
                                    repository.updateCurrentLocationName(name, forecast.updatedAtMillis)
                                }
                            }
                            available.copy(locationName = name)
                        }
                    }
                }
            } catch (exception: WeatherStorageException) {
                _state.update { it.copy(storageError = true) }
                weatherWithRefreshError(cached, WeatherError.STORAGE_ERROR)
            } catch (exception: IOException) {
                if (hasInternet()) weatherWithRefreshError(cached, WeatherError.SERVICE_UNAVAILABLE)
                else offlineWeather(stored, now)
            } catch (exception: JSONException) {
                WeatherResult.Error(WeatherError.STORAGE_ERROR)
            } catch (exception: SecurityException) {
                WeatherResult.Error(WeatherError.LOCATION_PERMISSION)
            }
            publishCurrent(result)
        }
    }

    /** Zapis tej samej prognozy, która już jest na ekranie, niczego nie wnosi — tylko by mrugnął. */
    private fun publishCached(result: WeatherResult) {
        val shown = _state.value.widget as? WeatherResult.Available
        val saved = result as? WeatherResult.Available
        if (shown != null && shown.forecast.updatedAtMillis == saved?.forecast?.updatedAtMillis) return
        publishCurrent(result)
    }

    private fun publishCurrent(result: WeatherResult) {
        _state.update {
            it.copy(widget = result, screen = if (it.selectedLocationId == null) result else it.screen)
        }
    }

    fun selectCurrent() {
        screenJob?.cancel()
        _state.update { it.copy(selectedLocationId = null, screen = it.widget) }
        refreshCurrent(force = true)
    }

    fun selectFavorite(location: WeatherLocation) {
        _state.update {
            it.copy(selectedLocationId = location.id, screen = WeatherResult.Loading)
        }
        loadFavorite(location)
    }

    private fun loadFavorite(location: WeatherLocation) {
        screenJob?.cancel()
        screenJob = viewModelScope.launch {
            val stored = handleStorageErrors(
                onError = {
                    _state.update { current ->
                        if (current.selectedLocationId == location.id) {
                            current.copy(screen = WeatherResult.Error(WeatherError.STORAGE_ERROR))
                        } else current
                    }
                    return@launch
                }
            ) { repository.load() }
            val cached = stored.cachedForecasts[location.id]?.let {
                WeatherResult.Available(location.name, it.asOf(Instant.now()), cached = true)
            }
            cached?.let { available ->
                _state.update { current ->
                    if (current.selectedLocationId == location.id) {
                        current.copy(screen = available)
                    } else current
                }
            }
            val result = try {
                if (hasInternet()) {
                    WeatherResult.Available(
                        location.name,
                        repository.fetchForecast(location, cache = true),
                        cached = false
                    )
                } else {
                    cached ?: WeatherResult.Error(WeatherError.OFFLINE_NO_CACHE)
                }
            } catch (exception: WeatherStorageException) {
                weatherWithRefreshError(cached, WeatherError.STORAGE_ERROR)
            } catch (exception: IOException) {
                weatherWithRefreshError(cached, WeatherError.SERVICE_UNAVAILABLE)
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
            handleStorageErrors(
                onError = {
                    _state.update {
                        it.copy(searchResults = emptyList(), searchLoading = false, searchError = true)
                    }
                }
            ) {
                val results = repository.searchLocations(query.trim())
                _state.update { it.copy(searchResults = results, searchLoading = false) }
            }
        }
    }

    fun addFavorite(location: WeatherLocation) {
        viewModelScope.launch {
            handleStorageErrors(onError = ::showStorageError) {
                repository.addLocation(location)
                val favorites = repository.load().locations
                _state.update { it.copy(favorites = favorites, storageError = false) }
                selectFavorite(location)
                refreshCurrent(force = true)
            }
        }
    }

    fun removeFavorite(location: WeatherLocation) {
        if (_state.value.selectedLocationId == location.id) screenJob?.cancel()
        viewModelScope.launch {
            handleStorageErrors(onError = ::showStorageError) {
                repository.removeLocation(location.id)
                val favorites = repository.load().locations
                _state.update { it.copy(favorites = favorites, storageError = false) }
                if (_state.value.selectedLocationId == location.id) {
                    selectCurrent()
                } else {
                    refreshCurrent(force = true)
                }
            }
        }
    }

    fun setLocationNameEnabled(enabled: Boolean) {
        viewModelScope.launch {
            handleStorageErrors(onError = ::showStorageError) {
                repository.setLocationNameEnabled(enabled)
                _state.update {
                    it.copy(locationNameEnabled = enabled, locationNameError = false, storageError = false)
                }
                refreshCurrent(force = true)
            }
        }
    }

    private fun showStorageError() {
        _state.update { it.copy(storageError = true) }
    }

    private fun hasInternet(): Boolean {
        val manager = connectivityManager
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasWorkingInternet() == true
    }

    private val connectivityManager: ConnectivityManager
        get() = getApplication<Application>().getSystemService(ConnectivityManager::class.java)

    private fun NetworkCapabilities.hasWorkingInternet(): Boolean =
        hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

    private fun hasLocationPermission(): Boolean =
        getApplication<Application>().checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private suspend fun currentLocation(): WeatherLocation? {
        val application = getApplication<Application>()
        val manager = application.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER)
            .filter { manager.hasProvider(it) && manager.isProviderEnabled(it) }
        val now = SystemClock.elapsedRealtimeNanos()
        val recentLocation = providers.mapNotNull(manager::getLastKnownLocation)
            .filter { isRecentLocation(it.elapsedRealtimeNanos, now) }
            .maxByOrNull { it.elapsedRealtimeNanos }
        val location = recentLocation ?: firstAvailableLocation<Location>(providers) { provider ->
            suspendCancellableCoroutine { continuation ->
                val cancellation = CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                if (application.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    throw SecurityException("Location permission not granted")
                }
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
        return location?.let { WeatherLocation(CURRENT_LOCATION_ID, "", it.latitude, it.longitude) }
    }

    @Suppress("DEPRECATION")
    private suspend fun currentLocationName(location: WeatherLocation): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(getApplication(), Locale.getDefault())
        val address = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(5_000) {
                    suspendCancellableCoroutine { continuation ->
                        geocoder.getFromLocation(
                            location.latitude,
                            location.longitude,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<android.location.Address>) {
                                    if (continuation.isActive) continuation.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    Log.w("Weather", "Location name lookup failed")
                                    if (continuation.isActive) continuation.resume(null)
                                }
                            }
                        )
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
                }
            }
        } catch (exception: IOException) {
            Log.w("Weather", "Location name lookup failed")
            null
        } catch (exception: SecurityException) {
            Log.w("Weather", "Location name lookup not permitted")
            null
        }
        return listOfNotNull(address?.locality, address?.subAdminArea, address?.adminArea)
            .firstOrNull { it.isNotBlank() }
    }
}
