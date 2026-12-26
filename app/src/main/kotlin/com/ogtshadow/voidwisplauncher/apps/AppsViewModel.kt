package com.ogtshadow.voidwisplauncher.apps

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.Trace
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ogtshadow.voidwisplauncher.R
import com.ogtshadow.voidwisplauncher.calendar.CalendarEvent
import com.ogtshadow.voidwisplauncher.calendar.CalendarRepository
import com.ogtshadow.voidwisplauncher.contacts.ContactActionsRepository
import com.ogtshadow.voidwisplauncher.contacts.ContactActionId
import com.ogtshadow.voidwisplauncher.contacts.ContactPhone
import com.ogtshadow.voidwisplauncher.contacts.ContactsRepository
import com.ogtshadow.voidwisplauncher.home.HomeActionsRepository
import com.ogtshadow.voidwisplauncher.search.AnswerSearchProvider
import com.ogtshadow.voidwisplauncher.search.CalendarSearchProvider
import com.ogtshadow.voidwisplauncher.search.CalendarSearchTexts
import com.ogtshadow.voidwisplauncher.search.ContactSearchProvider
import com.ogtshadow.voidwisplauncher.search.ContactSearchTexts
import com.ogtshadow.voidwisplauncher.search.AppSearchProvider
import com.ogtshadow.voidwisplauncher.search.PermissionSource
import com.ogtshadow.voidwisplauncher.search.SearchActionId
import com.ogtshadow.voidwisplauncher.search.SearchActionsRepository
import com.ogtshadow.voidwisplauncher.search.SearchEngineSettings
import com.ogtshadow.voidwisplauncher.search.SearchMemoryRepository
import com.ogtshadow.voidwisplauncher.search.SearchMode
import com.ogtshadow.voidwisplauncher.search.SearchProviderRegistry
import com.ogtshadow.voidwisplauncher.search.SearchQuery
import com.ogtshadow.voidwisplauncher.search.LauncherActionId
import com.ogtshadow.voidwisplauncher.search.LauncherActionSearchProvider
import com.ogtshadow.voidwisplauncher.search.SearchResult
import com.ogtshadow.voidwisplauncher.search.SearchResultPayload
import com.ogtshadow.voidwisplauncher.search.ShortcutSearchProvider
import com.ogtshadow.voidwisplauncher.search.SystemSettingsRepository
import com.ogtshadow.voidwisplauncher.search.SystemSettingsSearchProvider
import com.ogtshadow.voidwisplauncher.search.WebAddressSearchProvider
import com.ogtshadow.voidwisplauncher.search.WebSearchProvider
import com.ogtshadow.voidwisplauncher.search.WebSearchTexts
import com.ogtshadow.voidwisplauncher.search.ZoneCityRepository
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppsUiState(
    val apps: List<LauncherApp> = emptyList(),
    val frequentApps: List<LauncherApp> = emptyList(),
    val otherApps: List<LauncherApp> = emptyList(),
    val hiddenApps: List<LauncherApp> = emptyList(),
    val appTags: Map<String, List<String>> = emptyMap(),
    /** Nazwy i tagi przygotowane do wyszukiwania; wymieniany w całości przy każdym ładowaniu. */
    val searchIndex: AppSearchIndex<LauncherApp> = AppSearchIndex(),
    val usageAccessGranted: Boolean = false,
    /** Liczniki zmian pakietów zgłoszonych przez system — sygnał, czyje ikony mogły się zmienić. */
    val packageRevisions: Map<ProfilePackage, Int> = emptyMap(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val errorMessage: String? = null
)

/**
 * Wyniki paska wyszukiwania.
 *
 * [query] mówi, dla jakiego tekstu policzono [results]. Ekran porównuje je z aktualnym zapytaniem,
 * żeby nie pokazać komunikatu „brak dopasowań" dla wyników, które jeszcze nie dotarły.
 */
data class SearchUiState(
    val query: String = "",
    val mode: SearchMode = SearchMode.ALL,
    val results: List<SearchResult> = emptyList()
)

class AppsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherAppsRepository.get(application)
    private val searchActionsRepository = SearchActionsRepository(application)
    private val contactActionsRepository = ContactActionsRepository(application)
    private val contactsRepository = ContactsRepository(application)
    private val calendarRepository = CalendarRepository(application)
    private val homeActionsRepository = HomeActionsRepository(application)
    private val systemSettingsRepository = SystemSettingsRepository(application)
    private val searchMemoryRepository = SearchMemoryRepository(application)
    val searchMemory = searchMemoryRepository.memory
    private val zoneCityRepository = ZoneCityRepository()
    private val _uiState = MutableStateFlow(AppsUiState())
    val uiState = _uiState.asStateFlow()
    private var refreshJob: Job? = null
    private var lastRefreshDay: Long? = null
    private var aiTargetPackage: String? = null
    private var calendarApp: LauncherApp? = null
    private val searchTraceCookie = AtomicInteger()

    /** Bieżąca pogoda jednym zdaniem (`O7`); `null`, gdy nie ma czego pokazać. */
    private val weatherSummary = MutableStateFlow<String?>(null)

    private val shortcutsRepository = AppShortcutsRepository(application, viewModelScope)

    /** Skróty z nazwami aplikacji; bez ukrytych, żeby wyniki nie zdradzały ich rozmów (`H7`). */
    private val shortcutEntries: StateFlow<List<AppShortcutEntry>> = combine(
        shortcutsRepository.shortcuts,
        _uiState.map { it.apps to it.hiddenApps }.distinctUntilChanged()
    ) { shortcuts, (apps, hiddenApps) ->
        val visibleApps = apps - hiddenApps.toSet()
        appShortcutEntries(
            shortcuts = shortcuts,
            // Pakiet z kilkoma ikonami: zostaje pierwsza nazwa z listy.
            appLabels = buildMap {
                visibleApps.forEach { app ->
                    putIfAbsent(ProfilePackage(app.componentName.packageName, app.profileSerial), app.label)
                }
            }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Wyszukiwarki z ustawień; zmiana przelicza wyniki dla prefiksu `!`. */
    private val searchEngines = MutableStateFlow(SearchEngineSettings())

    private val searchRegistry = SearchProviderRegistry(
        providers = listOf(
            AnswerSearchProvider(
                cities = { zoneCityRepository.cities },
                dayLabel = { dayOffset ->
                    when {
                        dayOffset > 0 -> application.getString(R.string.day_tomorrow)
                        dayOffset < 0 -> application.getString(R.string.day_yesterday)
                        else -> null
                    }
                }
            ),
            AppSearchProvider(
                index = { _uiState.value.searchIndex },
                learnedChoices = { searchMemoryRepository.memory.value.choices }
            ),
            ContactSearchProvider(
                texts = ContactSearchTexts(
                    dialNumber = { number -> application.getString(R.string.number_dial, number) },
                    addContact = { name ->
                        if (name == null) {
                            application.getString(R.string.number_add_contact)
                        } else {
                            application.getString(R.string.add_contact_named, name)
                        }
                    }
                ),
                contactsSource = { contactsRepository.contacts.value }
            ),
            CalendarSearchProvider(
                texts = CalendarSearchTexts(
                    today = application.getString(R.string.day_today),
                    tomorrow = application.getString(R.string.day_tomorrow),
                    dayAfterTomorrow = application.getString(R.string.day_after_tomorrow),
                    openDay = { day -> application.getString(R.string.calendar_open_day, day) },
                    untitledEvent = application.getString(R.string.calendar_untitled),
                    allDay = application.getString(R.string.calendar_all_day),
                    from = { time -> application.getString(R.string.calendar_from, time) },
                    until = { time -> application.getString(R.string.calendar_until, time) }
                ),
                eventsSource = { calendarRepository.events.value }
            ),
            LauncherActionSearchProvider(
                titleOf = { action -> application.getString(action.labelResource) },
                subtitleOf = { action ->
                    weatherSummary.value.takeIf { action == LauncherActionId.WEATHER }
                }
            ),
            ShortcutSearchProvider(shortcutsSource = { shortcutEntries.value }),
            SystemSettingsSearchProvider(
                titleOf = { setting -> application.getString(setting.labelResource) },
                isAvailable = systemSettingsRepository::isAvailable
            ),
            WebSearchProvider(
                texts = WebSearchTexts(
                    searchWith = { engineName, text ->
                        application.getString(R.string.search_with_engine, engineName, text)
                    },
                    askAi = { text -> application.getString(R.string.search_ask_ai, text) }
                ),
                engines = { searchEngines.value.engines }
            ),
            WebAddressSearchProvider(
                titleOf = { address -> application.getString(R.string.search_open_address, address) }
            )
        )
    )

    /**
     * Wszystko poza tekstem zapytania, co może zmienić wyniki. Dostawcy czytają te dane sami;
     * tutaj liczy się tylko to, że nowa wartość przelicza wyniki. Nowe źródło = nowy wpis.
     */
    private val searchSources: List<Flow<Any?>> = listOf(
        _uiState.map { it.searchIndex }.distinctUntilChanged(),
        contactsRepository.contacts,
        calendarRepository.events,
        searchMemoryRepository.memory,
        searchEngines,
        weatherSummary,
        shortcutEntries
    )

    /**
     * Wyszukiwanie policzone poza kompozycją: każde nowe zapytanie anuluje poprzednie
     * ([mapLatest]), a praca dostawców idzie na [Dispatchers.IO].
     *
     * Migawka danych aplikacji jest częścią klucza, więc wyniki odświeżają się także po instalacji,
     * odinstalowaniu i po edycji tagów — nie tylko po zmianie tekstu. To samo z kontaktami (`K8`):
     * lista z [ContactsRepository] jest wymieniana w całości po każdym przeładowaniu, więc
     * porównanie kończy się zwykle na tożsamości obiektu.
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val searchUiState: StateFlow<SearchUiState> = combine(
        _uiState.map { it.searchQuery },
        combine(searchSources) { snapshots -> snapshots.toList() }
    ) { query, snapshots -> query to snapshots }
        .distinctUntilChanged()
        .debounce { searchRegistry.debounceMillis }
        .mapLatest { (query, _) -> buildSearchUiState(query) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SEARCH_SUBSCRIPTION_TIMEOUT_MILLIS),
            initialValue = SearchUiState()
        )

    /** Wydarzenia dla panelu pod zegarem; `null`, dopóki kalendarz nie jest wczytany. */
    val calendarEvents: StateFlow<List<CalendarEvent>?> = combine(
        calendarRepository.events,
        calendarRepository.isLoaded
    ) { events, isLoaded -> events.takeIf { isLoaded } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SEARCH_SUBSCRIPTION_TIMEOUT_MILLIS),
            initialValue = null
        )

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: android.os.UserHandle) =
            onPackagesChanged(user, packageName)

        override fun onPackageChanged(packageName: String, user: android.os.UserHandle) =
            onPackagesChanged(user, packageName)

        override fun onPackageRemoved(packageName: String, user: android.os.UserHandle) =
            onPackagesChanged(user, packageName)

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: android.os.UserHandle,
            replacing: Boolean
        ) = onPackagesChanged(user, *packageNames)

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: android.os.UserHandle,
            replacing: Boolean
        ) = onPackagesChanged(user, *packageNames)

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: List<ShortcutInfo>,
            user: android.os.UserHandle
        ) = shortcutsRepository.onPackagesChanged(listOf(repository.profilePackage(packageName, user)))
    }

    init {
        repository.registerCallback(callback, Handler(Looper.getMainLooper()))
        refreshApps()
    }

    override fun onCleared() {
        repository.unregisterCallback(callback)
        contactsRepository.close()
        calendarRepository.close()
    }

    /** Czytamy tylko źródła włączone i ze zgodą; reszta znika z pamięci. */
    fun setActiveSources(sources: Set<PermissionSource>) {
        contactsRepository.setActive(PermissionSource.CONTACTS in sources)
        calendarRepository.setActive(PermissionSource.CALENDAR in sources)
    }

    fun setShortcutsEnabled(enabled: Boolean) = shortcutsRepository.setEnabled(enabled)

    /** Launcher na ekranie; w tle skróty czekają z odczytem. */
    fun setVisible(visible: Boolean) = shortcutsRepository.setVisible(visible)

    /** Skróty daje system tylko domyślnemu launcherowi, a rolę można zmienić poza aplikacją. */
    fun refreshShortcutAccess() = shortcutsRepository.refreshAccess()

    fun setSearchMemoryEnabled(learning: Boolean, history: Boolean) =
        searchMemoryRepository.setEnabled(learning, history)

    fun setSearchEngines(settings: SearchEngineSettings) {
        searchEngines.value = settings
    }

    fun clearSearchMemory() = searchMemoryRepository.clear()

    /** Podsumowanie widgetu pogody dla wiersza „Pogoda" w wynikach. */
    fun setWeatherSummary(summary: String?) {
        weatherSummary.value = summary
    }

    fun refreshApps(delayMillis: Long = 0) {
        refreshJob?.cancel()
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        refreshJob = viewModelScope.launch {
            delay(delayMillis)
            try {
                val (apps, groupState) = withContext(Dispatchers.IO) {
                    val apps = repository.loadApps()
                    apps to repository.loadAppGroups(apps)
                }
                val appTags = withContext(Dispatchers.IO) {
                    repository.loadAppTags(apps)
                }
                val searchIndex = withContext(Dispatchers.Default) {
                    launcherAppSearchIndex(apps, groupState.hiddenApps, appTags)
                }
                _uiState.update {
                    it.copy(
                        apps = apps,
                        frequentApps = groupState.frequentApps,
                        otherApps = groupState.otherApps,
                        hiddenApps = groupState.hiddenApps,
                        appTags = appTags,
                        searchIndex = searchIndex,
                        usageAccessGranted = groupState.usageAccessGranted,
                        isLoading = false
                    )
                }
                lastRefreshDay = utcEpochDay()
            } catch (exception: SecurityException) {
                Log.e(TAG, "Unable to read launcher activities", exception)
                showError(R.string.apps_load_error)
            }
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAppGroupOverride(app: LauncherApp, override: AppGroupOverride) {
        saveAndRefresh { repository.setAppGroupOverride(app, override) }
    }

    /**
     * Wołane przy powrocie na ekran główny. Pełne przeładowanie tylko wtedy, gdy mogło się zmienić
     * coś, czego nie zgłasza `LauncherApps.Callback` — patrz [shouldRefreshAppsOnResume].
     */
    fun refreshUsageAccess() {
        val state = _uiState.value
        val shouldRefresh = shouldRefreshAppsOnResume(
            isLoading = state.isLoading,
            knownUsageAccess = state.usageAccessGranted,
            currentUsageAccess = repository.hasUsageStatsAccess(),
            lastRefreshDay = lastRefreshDay,
            today = utcEpochDay()
        )
        if (shouldRefresh) refreshApps()
    }

    private fun onPackagesChanged(user: android.os.UserHandle, vararg packageNames: String) {
        val packages = packageNames.map { repository.profilePackage(it, user) }
        _uiState.update { it.copy(packageRevisions = it.packageRevisions.withChanged(packages)) }
        shortcutsRepository.onPackagesChanged(packages)
        // Sklep aktualizuje aplikacje seriami i każda zgłasza się osobno — wczytujemy raz, po ciszy.
        refreshApps(PACKAGE_EVENTS_DEBOUNCE_MILLIS)
    }

    private fun utcEpochDay(): Long =
        Instant.now().atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()

    fun setAppTags(app: LauncherApp, tags: List<String>) {
        saveAndRefresh { repository.setAppTags(app, tags) }
    }

    private fun saveAndRefresh(save: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { save() }
                refreshApps()
            } catch (exception: IOException) {
                Log.e(TAG, "Unable to save app settings", exception)
                showError(R.string.settings_storage_error)
            }
        }
    }

    fun canPasteSearchQuery(): Boolean = searchActionsRepository.clipboardHasText()

    fun pasteSearchQuery() {
        searchActionsRepository.clipboardText()?.let(::setSearchQuery)
    }

    fun clearSearchQuery() {
        setSearchQuery("")
    }

    /**
     * Zatwierdzenie zapytania z klawiatury: uruchamia pierwszy wynik, a bez wyników —
     * domyślną wyszukiwarkę. Puste pole otwiera jej stronę główną.
     *
     * Wyniki są liczone od nowa zamiast czytane z [searchUiState], bo ten przepływ może jeszcze nie
     * nadążyć za ostatnim naciśniętym znakiem — uruchomienie aplikacji dopasowanej do krótszego
     * zapytania byłoby otwarciem czegoś innego, niż użytkownik widzi.
     *
     * @param onLauncherAction wywoływane, gdy pierwszym wynikiem jest akcja launchera — tę wykonuje
     *   ekran, bo to on przełącza ustawienia i pogodę.
     */
    fun submitSearch(onLauncherAction: (LauncherActionId) -> Unit) {
        viewModelScope.launch {
            val query = _uiState.value.searchQuery
            if (query.isBlank()) {
                performSearchAction(R.string.browser_unavailable) {
                    searchActionsRepository.openSearchEngine(searchEngines.value.defaultEngine)
                }
                return@launch
            }
            val state = buildSearchUiState(query)
            val payload = state.results.firstOrNull()?.payload
            when {
                // Pasek składa się i czyści, zanim wyniki się policzą, dlatego dalej idzie tekst
                // z chwili naciśnięcia, a nie bieżąca zawartość pola.
                payload is SearchResultPayload.App -> launchApp(payload.app, query)
                payload != null -> runSearchResult(payload, onLauncherAction)
                // Nic nie pasuje: szukaj w sieci (`S9`). Prefiks to jawny wybór, więc go nie zmieniamy.
                state.mode == SearchMode.ALL && !_uiState.value.isLoading ->
                    runSearchAction(SearchActionId.WEB, query)
            }
        }
    }

    /**
     * Uruchamia wynik paska dowolnego typu — z dotknięcia wiersza i z klawisza Enter.
     *
     * @param onLauncherAction akcje launchera wykonuje ekran (przełącza ustawienia i pogodę).
     */
    fun runSearchResult(payload: SearchResultPayload, onLauncherAction: (LauncherActionId) -> Unit) {
        when (payload) {
            is SearchResultPayload.App -> launchApp(payload.app)
            is SearchResultPayload.Answer -> copyAnswer(payload.copyText)
            is SearchResultPayload.WebSearch -> searchWeb(payload.engineKey, payload.text)
            is SearchResultPayload.OpenUrl -> performSearchAction(R.string.address_unavailable) {
                searchActionsRepository.openUrl(payload.url)
                searchMemoryRepository.recordSearch(payload.text)
            }
            is SearchResultPayload.AskAi -> askAi(payload.text)
            is SearchResultPayload.FillQuery -> setSearchQuery(payload.text)
            is SearchResultPayload.LauncherAction -> onLauncherAction(payload.id)
            is SearchResultPayload.Shortcut -> performSearchAction(R.string.shortcut_unavailable) {
                shortcutsRepository.launch(payload.packageName, payload.id, payload.profileSerial)
            }
            is SearchResultPayload.SystemSetting ->
                performSearchAction(R.string.system_setting_unavailable) {
                    systemSettingsRepository.open(payload.id)
                }
            is SearchResultPayload.Contact -> performSearchAction(R.string.contacts_app_unavailable) {
                contactActionsRepository.openContact(payload.id, payload.lookupKey)
            }
            is SearchResultPayload.DialNumber -> performSearchAction(R.string.dialer_unavailable) {
                contactActionsRepository.dial(payload.number)
            }
            is SearchResultPayload.CalendarEvent ->
                performSearchAction(R.string.calendar_app_unavailable) {
                    openCalendarEvent(payload)
                }
            is SearchResultPayload.CalendarDay -> openCalendar(payload.day)
            is SearchResultPayload.AddContact ->
                performSearchAction(R.string.contacts_app_unavailable) {
                    contactActionsRepository.addContact(payload.number, payload.name)
                }
        }
    }

    /** Aplikacja kalendarza z ustawień; `null` — wybór należy do systemu. */
    fun setCalendarApp(app: LauncherApp?) {
        calendarApp = app
    }

    /**
     * Kalendarz na wskazanym dniu: z daty na ekranie głównym i z wyników paska. Aplikacja, która
     * nie umie otworzyć konkretnego dnia (albo jest z innego profilu), po prostu się uruchamia.
     */
    fun openCalendar(day: LocalDate = LocalDate.now()) =
        performSearchAction(R.string.calendar_app_unavailable) {
            val app = calendarApp
            val timeMillis = calendarTimeMillis(day)
            when {
                app == null -> homeActionsRepository.openCalendar(timeMillis)
                app.user != Process.myUserHandle() -> repository.launchApp(app)
                else -> try {
                    homeActionsRepository.openCalendar(timeMillis, app.componentName.packageName)
                } catch (_: ActivityNotFoundException) {
                    repository.launchApp(app)
                }
            }
        }

    /**
     * Wydarzenia, którego wybrana aplikacja nie umie pokazać, nie zastępujemy jej ekranem
     * głównym — otwiera je wtedy systemowy kalendarz.
     */
    private fun openCalendarEvent(event: SearchResultPayload.CalendarEvent) {
        fun open(packageName: String?) = homeActionsRepository.openCalendarEvent(
            event.id,
            event.beginMillis,
            event.endMillis,
            packageName
        )
        val packageName = calendarApp
            ?.takeIf { it.user == Process.myUserHandle() }
            ?.componentName?.packageName
        try {
            open(packageName)
        } catch (exception: ActivityNotFoundException) {
            if (packageName == null) throw exception
            open(packageName = null)
        }
    }

    /**
     * Dziś kalendarz otwiera się na bieżącej godzinie, inne dni w południe: północ czytana przez
     * aplikację w UTC wypadałaby u nas jeszcze poprzedniego dnia.
     */
    private fun calendarTimeMillis(day: LocalDate): Long =
        if (day == LocalDate.now()) {
            System.currentTimeMillis()
        } else {
            day.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

    /** Kopiuje odpowiedź; pole czyści się razem ze złożeniem paska. */
    private fun copyAnswer(text: String) {
        searchActionsRepository.copyText(text)
        // Od Androida 13 kopiowanie potwierdza sam system.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            _uiState.update {
                it.copy(errorMessage = getApplication<Application>().getString(R.string.answer_copied))
            }
        }
    }

    /** Numery kontaktu do menu przytrzymania (`D6`), czytane w chwili otwarcia menu. */
    suspend fun contactPhones(contactId: Long): List<ContactPhone> =
        contactsRepository.phoneNumbers(contactId)

    /**
     * Pozycja menu przytrzymania kontaktu (`K5`).
     *
     * @param number wybrany numer dla „Zadzwoń”/„SMS”; `null` — brak numeru, zostaje karta kontaktu.
     */
    fun runContactAction(contact: SearchResultPayload.Contact, action: ContactActionId, number: String?) {
        when {
            action == ContactActionId.OPEN || number == null ->
                performSearchAction(R.string.contacts_app_unavailable) {
                    contactActionsRepository.openContact(contact.id, contact.lookupKey)
                }
            action == ContactActionId.CALL -> performSearchAction(R.string.dialer_unavailable) {
                contactActionsRepository.dial(number)
            }
            else -> performSearchAction(R.string.sms_unavailable) {
                contactActionsRepository.message(number)
            }
        }
    }

    /**
     * Wykonuje na tekście akcję paska wskazaną jej identyfikatorem (patrz `searchActionsFor`).
     * Do ostatnich wyszukiwań trafia tylko to, co ktoś świadomie wysłał poza launcher (`U6`).
     */
    fun runSearchAction(actionId: SearchActionId) =
        runSearchAction(actionId, _uiState.value.searchQuery)

    private fun runSearchAction(actionId: SearchActionId, query: String) {
        val text = parsedQuery(query).raw.trim()
        if (text.isEmpty()) return
        when (actionId) {
            SearchActionId.AI -> askAi(text)
            SearchActionId.WEB -> searchWeb(searchEngines.value.defaultEngine.key, text)
            SearchActionId.PLAY_STORE -> performSearchAction(R.string.play_store_unavailable) {
                searchActionsRepository.searchPlayStore(text)
                searchMemoryRepository.recordSearch(text)
            }
            SearchActionId.SHARE -> performSearchAction(R.string.share_unavailable) {
                searchActionsRepository.shareText(text)
            }
        }
    }

    private fun askAi(text: String) = performSearchAction(R.string.ai_unavailable) {
        searchActionsRepository.searchWithAi(text, aiTargetPackage)
        searchMemoryRepository.recordSearch(text)
    }

    private fun searchWeb(engineKey: String, text: String) {
        val engine = searchEngines.value.find(engineKey) ?: return
        performSearchAction(R.string.browser_unavailable) {
            searchActionsRepository.searchWeb(engine, text)
            searchMemoryRepository.recordSearch(text)
        }
    }

    /** Pakiet wybranej aplikacji AI; `null` — systemowy wybór aplikacji. */
    fun setAiTargetPackage(packageName: String?) {
        aiTargetPackage = packageName
    }

    fun launchApp(app: LauncherApp) = launchApp(app, _uiState.value.searchQuery)

    private fun launchApp(app: LauncherApp, query: String) {
        try {
            repository.launchApp(app)
            // Z docka i widgetów zapytanie jest puste, więc uczą tylko wybory z wyników.
            searchMemoryRepository.recordChoice(
                normalizedQuery = SearchQuery.of(query).normalized,
                appKey = app.stableKey
            )
            _uiState.update { it.copy(searchQuery = "") }
        } catch (exception: ActivityNotFoundException) {
            Log.e(TAG, "Launcher activity is no longer available: ${app.stableKey}", exception)
            showError(R.string.app_launch_error)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied while launching ${app.stableKey}", exception)
            showError(R.string.app_launch_error)
        }
    }

    fun showAppDetails(app: LauncherApp) {
        try {
            repository.showAppDetails(app)
        } catch (exception: ActivityNotFoundException) {
            Log.e(TAG, "Unable to open app details for ${app.stableKey}", exception)
            showError(R.string.app_info_error)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied while opening app details for ${app.stableKey}", exception)
            showError(R.string.app_info_error)
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun parsedQuery(text: String) = SearchQuery.of(text, searchEngines.value.engines)

    private suspend fun buildSearchUiState(query: String): SearchUiState {
        val searchQuery = parsedQuery(query)
        val results = if (searchQuery.isBlank) {
            emptyList()
        } else {
            // Znacznik dla benchmarku pisania (`searchTyping`); bez treści zapytania w nazwie.
            val traceCookie = searchTraceCookie.incrementAndGet()
            Trace.beginAsyncSection(SEARCH_TRACE_SECTION, traceCookie)
            try {
                withContext(Dispatchers.IO) { searchRegistry.search(searchQuery) }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (exception: Exception) {
                Log.e(TAG, "Search provider failed for query of length ${query.length}", exception)
                emptyList()
            } finally {
                Trace.endAsyncSection(SEARCH_TRACE_SECTION, traceCookie)
            }
        }
        return SearchUiState(query = query, mode = searchQuery.mode, results = results)
    }

    private fun showError(messageResource: Int) {
        _uiState.update {
            it.copy(
                isLoading = false,
                errorMessage = getApplication<Application>().getString(messageResource)
            )
        }
    }

    /** Uruchamia coś poza launcherem; po udanym starcie czyści pole, a błąd zamienia na komunikat. */
    private inline fun performSearchAction(
        errorMessageResource: Int,
        action: () -> Unit
    ) {
        try {
            action()
            clearSearchQuery()
        } catch (exception: ActivityNotFoundException) {
            Log.e(TAG, "No activity available for search action", exception)
            showError(errorMessageResource)
        } catch (exception: SecurityException) {
            Log.e(TAG, "Permission denied for search action", exception)
            showError(errorMessageResource)
        }
    }

    private companion object {
        const val TAG = "AppsViewModel"
        const val PACKAGE_EVENTS_DEBOUNCE_MILLIS = 300L
        const val SEARCH_TRACE_SECTION = "voidwisp:search"
        const val SEARCH_SUBSCRIPTION_TIMEOUT_MILLIS = 5_000L
    }
}
