package com.example.viewmodel

import android.app.Application
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.ApkInstallerRepository
import com.example.data.AudioEngine
import com.example.data.DeviceTelemetryProvider
import com.example.data.FilesRepository
import com.example.data.GeocodingResultDto
import com.example.data.PlaceholderAiRepository
import com.example.data.PreferencesRepository
import com.example.data.WeatherRepository
import com.example.model.AiUiState
import com.example.model.ApkInstallStatus
import com.example.model.ApkPackageInfo
import com.example.model.BrowserBookmark
import com.example.model.CalcHistoryItem
import com.example.model.ChatMessage
import com.example.model.DeviceTelemetry
import com.example.model.EqPreset
import com.example.model.FileEntry
import com.example.model.FileSortMode
import com.example.model.InstallerHistoryItem
import com.example.model.MusicPlayerState
import com.example.model.NotificationCategory
import com.example.model.OsNotification
import com.example.model.OsPreferences
import com.example.model.OsScreen
import com.example.model.TrackItem
import com.example.model.WeatherUiState
import com.example.ui.theme.AccentPreset
import com.example.util.ExternalAppLauncher
import com.example.util.LaunchResult
import com.example.util.MathEvaluator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

class RatOsViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val prefsRepo = PreferencesRepository(appContext)
    private val telemetryProvider = DeviceTelemetryProvider(appContext)
    val weatherRepo = WeatherRepository(appContext)
    private val filesRepo = FilesRepository(appContext)
    private val audioEngine = AudioEngine(appContext)
    private val apkInstallerRepo = ApkInstallerRepository(appContext)
    private val aiRepository: AiRepository = PlaceholderAiRepository()

    val isLiveAiEnabled: Boolean = aiRepository.isLiveAiEnabled

    private val shortTimeFormat = SimpleDateFormat("HH:mm", Locale("pt", "BR"))

    // Navigation state
    private val _currentScreen = MutableStateFlow(OsScreen.HOME)
    val currentScreen: StateFlow<OsScreen> = _currentScreen.asStateFlow()

    private val _notificationShadeOpen = MutableStateFlow(false)
    val notificationShadeOpen: StateFlow<Boolean> = _notificationShadeOpen.asStateFlow()

    // Persisted Preferences
    val preferences: StateFlow<OsPreferences> = prefsRepo.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OsPreferences(),
    )

    val bookmarks: StateFlow<List<BrowserBookmark>> = prefsRepo.bookmarksFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val browserHistory: StateFlow<List<String>> = prefsRepo.browserHistoryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    val calcHistory: StateFlow<List<CalcHistoryItem>> = prefsRepo.calcHistoryFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    // Clock
    private val _now = MutableStateFlow(Date())
    val now: StateFlow<Date> = _now.asStateFlow()

    // Real Telemetry
    private val _telemetry = MutableStateFlow(DeviceTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    // Weather (Real Open-Meteo only when available)
    private val _weatherState = MutableStateFlow<WeatherUiState>(WeatherUiState.Unavailable)
    val weatherState: StateFlow<WeatherUiState> = _weatherState.asStateFlow()

    private val _cityResults = MutableStateFlow<List<GeocodingResultDto>>(emptyList())
    val cityResults: StateFlow<List<GeocodingResultDto>> = _cityResults.asStateFlow()

    private val _isSearchingCity = MutableStateFlow(false)
    val isSearchingCity: StateFlow<Boolean> = _isSearchingCity.asStateFlow()

    // Notifications (Live real events)
    private val _notifications = MutableStateFlow<List<OsNotification>>(emptyList())
    val notifications: StateFlow<List<OsNotification>> = _notifications.asStateFlow()

    // Unified Home Search
    private val _homeSearchQuery = MutableStateFlow("")
    val homeSearchQuery: StateFlow<String> = _homeSearchQuery.asStateFlow()

    // Browser State
    private val _browserPendingUrl = MutableStateFlow<String?>(null)
    val browserPendingUrl: StateFlow<String?> = _browserPendingUrl.asStateFlow()

    // Files State
    private val _filesCurrentPath = MutableStateFlow("")
    val filesCurrentPath: StateFlow<String> = _filesCurrentPath.asStateFlow()

    private val _filesEntries = MutableStateFlow<List<FileEntry>>(emptyList())
    val filesEntries: StateFlow<List<FileEntry>> = _filesEntries.asStateFlow()

    private val _filesSortMode = MutableStateFlow(FileSortMode.NAME)
    val filesSortMode: StateFlow<FileSortMode> = _filesSortMode.asStateFlow()

    private val _filesGridView = MutableStateFlow(false)
    val filesGridView: StateFlow<Boolean> = _filesGridView.asStateFlow()

    private val _filesMessage = MutableStateFlow<String?>(null)
    val filesMessage: StateFlow<String?> = _filesMessage.asStateFlow()

    // Music State
    private val _tracks = MutableStateFlow<List<TrackItem>>(AudioEngine.builtInTracks)
    val tracks: StateFlow<List<TrackItem>> = _tracks.asStateFlow()

    private val _musicState = MutableStateFlow(
        MusicPlayerState(durationSec = AudioEngine.builtInTracks.first().durationSec)
    )
    val musicState: StateFlow<MusicPlayerState> = _musicState.asStateFlow()
    private var musicTimerJob: Job? = null

    // Calculator State
    private val _calcExpression = MutableStateFlow("")
    val calcExpression: StateFlow<String> = _calcExpression.asStateFlow()

    private val _calcPreview = MutableStateFlow("")
    val calcPreview: StateFlow<String> = _calcPreview.asStateFlow()

    private val _calcScientific = MutableStateFlow(false)
    val calcScientific: StateFlow<Boolean> = _calcScientific.asStateFlow()

    // AI Chat State
    private val _chatMessages = MutableStateFlow(
        listOf(
            ChatMessage(
                id = "ai_welcome",
                isUser = false,
                text = "Olá! Sou o RAT AI.\n\nNo momento estou em modo demonstração local porque o Firebase AI Logic não está ativado neste projeto. Posso mostrar exemplos de respostas e consultar métricas reais lidas deste aparelho.",
                timestampLabel = shortTimeFormat.format(Date()),
                isSampleNotice = true,
            )
        )
    )
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()

    private val _aiUiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiUiState: StateFlow<AiUiState> = _aiUiState.asStateFlow()

    // RAT Installer State
    private val _apkInstallStatus = MutableStateFlow<ApkInstallStatus>(ApkInstallStatus.Idle)
    val apkInstallStatus: StateFlow<ApkInstallStatus> = _apkInstallStatus.asStateFlow()

    private val _canInstallUnknownApps = MutableStateFlow(apkInstallerRepo.canRequestPackageInstalls())
    val canInstallUnknownApps: StateFlow<Boolean> = _canInstallUnknownApps.asStateFlow()

    private val _stagedApkCacheBytes = MutableStateFlow(apkInstallerRepo.getStagedCacheBytes())
    val stagedApkCacheBytes: StateFlow<Long> = _stagedApkCacheBytes.asStateFlow()

    private val _installerHistory = MutableStateFlow<List<InstallerHistoryItem>>(emptyList())
    val installerHistory: StateFlow<List<InstallerHistoryItem>> = _installerHistory.asStateFlow()

    init {
        startClockLoop()
        startTelemetryLoop()
        refreshFiles()
        seedInitialNotifications()
        initializeWeatherAndEq()
    }

    private fun startClockLoop() {
        viewModelScope.launch {
            while (isActive) {
                _now.value = Date()
                delay(1_000L)
            }
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                val snap = withContext(Dispatchers.Default) {
                    telemetryProvider.snapshot(_telemetry.value.ramHistory)
                }
                _telemetry.value = snap
                delay(2_500L)
            }
        }
    }

    private fun initializeWeatherAndEq() {
        viewModelScope.launch {
            val prefs = prefsRepo.preferencesFlow.first()
            audioEngine.setEqPreset(prefs.eqPreset)
            if (prefs.autoRefreshWeather) {
                val savedLat = prefs.weatherLat
                val savedLon = prefs.weatherLon
                if (savedLat != null && savedLon != null) {
                    _weatherState.value = WeatherUiState.Loading
                    _weatherState.value = weatherRepo.fetchWeather(
                        lat = savedLat,
                        lon = savedLon,
                        locationName = prefs.weatherCityName,
                        isFromGps = false,
                    )
                } else if (weatherRepo.hasLocationPermission()) {
                    refreshWeatherFromGps()
                } else {
                    _weatherState.value = WeatherUiState.PermissionNeeded
                }
            } else {
                _weatherState.value = WeatherUiState.Unavailable
            }
        }
    }

    private fun seedInitialNotifications() {
        val snap = telemetryProvider.snapshot(emptyList())
        _telemetry.value = snap
        val items = mutableListOf<OsNotification>()
        items.add(
            OsNotification(
                id = "notif_boot",
                title = "RAT OS inicializado",
                message = "Painel holográfico ativo em ${snap.realManufacturer} ${snap.realModel} (Android ${snap.realAndroidVersion}).",
                timestampLabel = shortTimeFormat.format(Date()),
                category = NotificationCategory.SYSTEM,
                actionScreen = OsScreen.DEVICE,
            )
        )
        snap.realBatteryPercent?.let { pct ->
            val chargeLabel = if (snap.realBatteryCharging == true) "carregando" else "em descarga"
            items.add(
                OsNotification(
                    id = "notif_battery",
                    title = "Bateria em $pct%",
                    message = "Status real do aparelho: $chargeLabel.",
                    timestampLabel = shortTimeFormat.format(Date()),
                    category = NotificationCategory.SYSTEM,
                    actionScreen = OsScreen.DEVICE,
                )
            )
        }
        if (!isLiveAiEnabled) {
            items.add(
                OsNotification(
                    id = "notif_ai_notice",
                    title = "RAT AI em modo demonstração",
                    message = "Firebase AI Logic não ativado. As respostas do assistente são exemplos locais.",
                    timestampLabel = shortTimeFormat.format(Date()),
                    category = NotificationCategory.SECURITY,
                    actionScreen = OsScreen.AI,
                )
            )
        }
        _notifications.value = items
    }

    fun pushNotification(
        title: String,
        message: String,
        category: NotificationCategory,
        actionScreen: OsScreen? = null,
    ) {
        val notif = OsNotification(
            id = UUID.randomUUID().toString(),
            title = title,
            message = message,
            timestampLabel = shortTimeFormat.format(Date()),
            category = category,
            actionScreen = actionScreen,
        )
        _notifications.update { (listOf(notif) + it).take(20) }
    }

    fun dismissNotification(id: String) {
        _notifications.update { list -> list.filterNot { it.id == id } }
    }

    fun clearAllNotifications() {
        _notifications.value = emptyList()
    }

    fun openScreen(screen: OsScreen) {
        _notificationShadeOpen.value = false
        _currentScreen.value = screen
        if (screen == OsScreen.FILES) {
            refreshFiles()
        } else if (screen == OsScreen.DEVICE) {
            refreshTelemetryNow()
        } else if (screen == OsScreen.INSTALLER) {
            refreshInstallerPermission()
        }
    }

    // Official External Apps: Play Store & YouTube
    fun launchPlayStore() {
        val outcome = ExternalAppLauncher.launchPlayStore(appContext)
        handleExternalLaunchOutcome(outcome, "Play Store")
    }

    fun launchYouTube() {
        val outcome = ExternalAppLauncher.launchYouTube(appContext)
        handleExternalLaunchOutcome(outcome, "YouTube")
    }

    private fun handleExternalLaunchOutcome(
        outcome: com.example.util.ExternalLaunchOutcome,
        appName: String,
    ) {
        _statusBanner.value = outcome.message
        pushNotification(
            title = appName,
            message = outcome.message,
            category = NotificationCategory.SYSTEM,
        )
        if (outcome.result == LaunchResult.FALLBACK_TO_RAT_BROWSER && !outcome.fallbackUrl.isNullOrBlank()) {
            launchBrowserWithUrl(outcome.fallbackUrl)
        }
    }

    // RAT Installer Actions
    fun refreshInstallerPermission() {
        _canInstallUnknownApps.value = apkInstallerRepo.canRequestPackageInstalls()
        _stagedApkCacheBytes.value = apkInstallerRepo.getStagedCacheBytes()
    }

    fun buildUnknownSourcesSettingsIntent(): android.content.Intent =
        apkInstallerRepo.buildUnknownSourcesSettingsIntent()

    fun buildApkInstallIntent(stagedPath: String): Result<android.content.Intent> =
        apkInstallerRepo.buildInstallIntent(stagedPath)

    fun inspectApkUri(uri: Uri) {
        viewModelScope.launch {
            _apkInstallStatus.value = ApkInstallStatus.Inspecting
            _canInstallUnknownApps.value = apkInstallerRepo.canRequestPackageInstalls()
            apkInstallerRepo.stageAndInspectApk(uri)
                .onSuccess { info ->
                    _stagedApkCacheBytes.value = apkInstallerRepo.getStagedCacheBytes()
                    _apkInstallStatus.value = if (_canInstallUnknownApps.value) {
                        ApkInstallStatus.Ready(info)
                    } else {
                        ApkInstallStatus.PermissionRequired(info)
                    }
                    pushNotification(
                        title = "APK pronto para revisão",
                        message = "${info.appName} (${info.packageName}) · v${info.versionName}",
                        category = NotificationCategory.FILES,
                        actionScreen = OsScreen.INSTALLER,
                    )
                }
                .onFailure { err ->
                    _stagedApkCacheBytes.value = apkInstallerRepo.getStagedCacheBytes()
                    _apkInstallStatus.value = ApkInstallStatus.Error(
                        err.localizedMessage ?: "Não foi possível ler o arquivo APK."
                    )
                }
        }
    }

    fun markApkInstalling(info: ApkPackageInfo) {
        _apkInstallStatus.value = ApkInstallStatus.Installing(info)
    }

    fun onApkInstallActivityResult(resultCode: Int) {
        val current = _apkInstallStatus.value
        val info = when (current) {
            is ApkInstallStatus.Installing -> current.info
            is ApkInstallStatus.Ready -> current.info
            is ApkInstallStatus.PermissionRequired -> current.info
            else -> null
        } ?: return

        val nowInstalledVersion = apkInstallerRepo.readInstalledVersion(info.packageName)
        val installedOk = resultCode == android.app.Activity.RESULT_OK ||
            (nowInstalledVersion != null && nowInstalledVersion != info.alreadyInstalledVersion)

        val timeLabel = shortTimeFormat.format(Date())
        if (installedOk) {
            val msg = "${info.appName} (${info.packageName}) foi instalado via instalador oficial do Android."
            _apkInstallStatus.value = ApkInstallStatus.Success(msg, info.packageName)
            _installerHistory.update {
                listOf(
                    InstallerHistoryItem(
                        id = UUID.randomUUID().toString(),
                        appName = info.appName,
                        packageName = info.packageName,
                        versionLabel = info.versionName,
                        outcomeLabel = "Instalado",
                        isSuccess = true,
                        timestampLabel = timeLabel,
                    )
                ) + it
            }
            pushNotification("Aplicativo instalado", msg, NotificationCategory.SYSTEM, OsScreen.INSTALLER)
        } else {
            val msg = "Instalação não concluída ou cancelada pelo usuário. Toque em Verificar se o sistema terminou em segundo plano."
            _apkInstallStatus.value = ApkInstallStatus.Cancelled(msg)
            _installerHistory.update {
                listOf(
                    InstallerHistoryItem(
                        id = UUID.randomUUID().toString(),
                        appName = info.appName,
                        packageName = info.packageName,
                        versionLabel = info.versionName,
                        outcomeLabel = "Cancelado",
                        isSuccess = false,
                        timestampLabel = timeLabel,
                    )
                ) + it
            }
        }
    }

    fun verifyInstalledApk(info: ApkPackageInfo) {
        val version = apkInstallerRepo.readInstalledVersion(info.packageName)
        if (version != null) {
            val msg = "${info.appName} está instalado no dispositivo (v$version)."
            _apkInstallStatus.value = ApkInstallStatus.Success(msg, info.packageName)
            _installerHistory.update { list ->
                if (list.any { it.packageName == info.packageName && it.isSuccess }) list
                else listOf(
                    InstallerHistoryItem(
                        id = UUID.randomUUID().toString(),
                        appName = info.appName,
                        packageName = info.packageName,
                        versionLabel = version,
                        outcomeLabel = "Instalado",
                        isSuccess = true,
                        timestampLabel = shortTimeFormat.format(Date()),
                    )
                ) + list
            }
        } else {
            _statusBanner.value = "${info.appName} ainda não aparece como instalado."
        }
    }

    fun clearStagedApkCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { apkInstallerRepo.clearStagedApks() }
            _stagedApkCacheBytes.value = apkInstallerRepo.getStagedCacheBytes()
            if (_apkInstallStatus.value is ApkInstallStatus.Ready ||
                _apkInstallStatus.value is ApkInstallStatus.PermissionRequired
            ) {
                _apkInstallStatus.value = ApkInstallStatus.Idle
            }
            _statusBanner.value = "Cache de APKs limpo (${DeviceTelemetryProvider.formatBytes(freed)} liberados)."
        }
    }

    fun resetInstallerStatus() {
        _apkInstallStatus.value = ApkInstallStatus.Idle
    }

    fun goHome() {
        _notificationShadeOpen.value = false
        _currentScreen.value = OsScreen.HOME
    }

    fun toggleNotificationShade(open: Boolean) {
        _notificationShadeOpen.value = open
    }

    fun updateHomeSearch(query: String) {
        _homeSearchQuery.value = query
    }

    fun launchBrowserWithUrl(url: String) {
        _browserPendingUrl.value = url
        openScreen(OsScreen.BROWSER)
    }

    fun consumePendingBrowserUrl() {
        _browserPendingUrl.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    // Telemetry Actions
    fun refreshTelemetryNow() {
        viewModelScope.launch {
            val snap = withContext(Dispatchers.Default) {
                telemetryProvider.snapshot(_telemetry.value.ramHistory)
            }
            _telemetry.value = snap
        }
    }

    fun clearAppCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { telemetryProvider.clearAppCache() }
            refreshTelemetryNow()
            val formatted = DeviceTelemetryProvider.formatBytes(freed)
            _statusBanner.value = "Cache temporário limpo: $formatted liberados."
            pushNotification(
                title = "Otimização concluída",
                message = "Cache do aplicativo limpo ($formatted liberados).",
                category = NotificationCategory.SYSTEM,
                actionScreen = OsScreen.DEVICE,
            )
        }
    }

    // Weather Actions
    fun refreshWeatherFromGps() {
        viewModelScope.launch {
            if (!weatherRepo.hasLocationPermission()) {
                val prefs = preferences.value
                if (prefs.weatherLat != null && prefs.weatherLon != null) {
                    _weatherState.value = WeatherUiState.Loading
                    _weatherState.value = weatherRepo.fetchWeather(
                        prefs.weatherLat,
                        prefs.weatherLon,
                        prefs.weatherCityName,
                        isFromGps = false,
                    )
                } else {
                    _weatherState.value = WeatherUiState.PermissionNeeded
                }
                return@launch
            }
            _weatherState.value = WeatherUiState.Loading
            val loc = withContext(Dispatchers.IO) { weatherRepo.readLastKnownLocation() }
            if (loc == null) {
                val prefs = preferences.value
                if (prefs.weatherLat != null && prefs.weatherLon != null) {
                    _weatherState.value = weatherRepo.fetchWeather(
                        prefs.weatherLat,
                        prefs.weatherLon,
                        prefs.weatherCityName,
                        isFromGps = false,
                    )
                } else {
                    _weatherState.value = WeatherUiState.Error(
                        "Localização indisponível no aparelho. Busque sua cidade manualmente."
                    )
                }
                return@launch
            }
            val result = weatherRepo.fetchWeather(
                lat = loc.latitude,
                lon = loc.longitude,
                locationName = "Localização atual (GPS)",
                isFromGps = true,
            )
            _weatherState.value = result
            if (result is WeatherUiState.Success) {
                pushNotification(
                    title = "Clima atualizado",
                    message = "${result.conditionLabel} · ${String.format(Locale.US, "%.1f°C", result.temperatureC)} (${result.locationName}).",
                    category = NotificationCategory.WEATHER,
                )
            }
        }
    }

    fun searchCities(query: String) {
        viewModelScope.launch {
            _isSearchingCity.value = true
            weatherRepo.searchCities(query)
                .onSuccess { _cityResults.value = it }
                .onFailure { _cityResults.value = emptyList() }
            _isSearchingCity.value = false
        }
    }

    fun selectCity(city: GeocodingResultDto) {
        viewModelScope.launch {
            val displayName = listOfNotNull(city.name, city.admin1, city.country)
                .distinct()
                .take(2)
                .joinToString(", ")
            prefsRepo.saveWeatherLocation(displayName, city.latitude, city.longitude)
            _cityResults.value = emptyList()
            _weatherState.value = WeatherUiState.Loading
            val result = weatherRepo.fetchWeather(
                lat = city.latitude,
                lon = city.longitude,
                locationName = displayName,
                isFromGps = false,
            )
            _weatherState.value = result
            if (result is WeatherUiState.Success) {
                pushNotification(
                    title = "Clima: $displayName",
                    message = "${result.conditionLabel} · ${String.format(Locale.US, "%.1f°C", result.temperatureC)}.",
                    category = NotificationCategory.WEATHER,
                )
            }
        }
    }

    // Browser Actions
    fun addBookmark(title: String, url: String) {
        viewModelScope.launch {
            val cleanUrl = normalizeUrl(url)
            val current = bookmarks.value
            if (current.any { it.url == cleanUrl }) return@launch
            val updated = current + BrowserBookmark(
                id = UUID.randomUUID().toString(),
                title = title.ifBlank { cleanUrl.removePrefix("https://").take(22) },
                url = cleanUrl,
            )
            prefsRepo.saveBookmarks(updated)
        }
    }

    fun removeBookmark(id: String) {
        viewModelScope.launch {
            prefsRepo.saveBookmarks(bookmarks.value.filterNot { it.id == id })
        }
    }

    fun recordBrowserHistory(url: String) {
        viewModelScope.launch { prefsRepo.addBrowserHistory(url) }
    }

    fun clearBrowserHistory() {
        viewModelScope.launch {
            prefsRepo.clearBrowserHistory()
            _statusBanner.value = "Histórico do RAT Browser limpo."
        }
    }

    fun setBrowserDemoMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setBrowserHomeDemoMode(enabled) }
    }

    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return "https://duckduckgo.com"
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) return trimmed
        return if (trimmed.contains('.') && !trimmed.contains(' ')) {
            "https://$trimmed"
        } else {
            "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
        }
    }

    // Files Actions
    fun refreshFiles(path: String = _filesCurrentPath.value) {
        viewModelScope.launch {
            _filesCurrentPath.value = path
            val list = filesRepo.listDirectory(path)
            _filesEntries.value = sortFiles(list, _filesSortMode.value)
        }
    }

    fun navigateFilesUp() {
        val current = _filesCurrentPath.value
        if (current.isBlank()) return
        val parent = current.substringBeforeLast('/', missingDelimiterValue = "")
        refreshFiles(parent)
    }

    fun setFileSortMode(mode: FileSortMode) {
        _filesSortMode.value = mode
        _filesEntries.value = sortFiles(_filesEntries.value, mode)
    }

    fun toggleFilesGridView() {
        _filesGridView.update { !it }
    }

    private fun sortFiles(list: List<FileEntry>, mode: FileSortMode): List<FileEntry> {
        val comparator = when (mode) {
            FileSortMode.NAME -> compareByDescending<FileEntry> { it.isDirectory }.thenBy { it.name.lowercase() }
            FileSortMode.DATE -> compareByDescending<FileEntry> { it.isDirectory }.thenByDescending { it.lastModifiedMs }
            FileSortMode.SIZE -> compareByDescending<FileEntry> { it.isDirectory }.thenByDescending { it.sizeBytes }
        }
        return list.sortedWith(comparator)
    }

    fun createFolder(name: String) {
        viewModelScope.launch {
            filesRepo.createFolder(_filesCurrentPath.value, name)
                .onSuccess {
                    _filesMessage.value = "Pasta '$name' criada."
                    refreshFiles()
                    pushNotification("Pasta criada", "Nova pasta '$name' no RAT Files.", NotificationCategory.FILES, OsScreen.FILES)
                }
                .onFailure { _filesMessage.value = it.localizedMessage ?: "Erro ao criar pasta." }
        }
    }

    fun saveTextFile(name: String, content: String) {
        viewModelScope.launch {
            filesRepo.createOrUpdateTextFile(_filesCurrentPath.value, name, content)
                .onSuccess {
                    _filesMessage.value = "Arquivo salvo."
                    refreshFiles()
                    pushNotification("Arquivo salvo", "'$name' atualizado no workspace local.", NotificationCategory.FILES, OsScreen.FILES)
                }
                .onFailure { _filesMessage.value = it.localizedMessage ?: "Erro ao salvar arquivo." }
        }
    }

    suspend fun readFileContent(relativePath: String): Result<String> = filesRepo.readTextFile(relativePath)

    suspend fun getFileAbsolutePath(relativePath: String): String = filesRepo.getFileAbsolutePath(relativePath)

    fun deleteFileEntry(relativePath: String, name: String) {
        viewModelScope.launch {
            filesRepo.deleteEntry(relativePath)
                .onSuccess {
                    _filesMessage.value = "'$name' removido."
                    refreshFiles()
                }
                .onFailure { _filesMessage.value = it.localizedMessage ?: "Erro ao remover." }
        }
    }

    fun renameFileEntry(relativePath: String, newName: String) {
        viewModelScope.launch {
            filesRepo.renameEntry(relativePath, newName)
                .onSuccess {
                    _filesMessage.value = "Renomeado para '$newName'."
                    refreshFiles()
                }
                .onFailure { _filesMessage.value = it.localizedMessage ?: "Erro ao renomear." }
        }
    }

    fun duplicateFileEntry(relativePath: String) {
        viewModelScope.launch {
            filesRepo.duplicateEntry(relativePath)
                .onSuccess {
                    _filesMessage.value = "Cópia criada."
                    refreshFiles()
                }
                .onFailure { _filesMessage.value = it.localizedMessage ?: "Erro ao duplicar." }
        }
    }

    fun importFileUri(uri: Uri) {
        viewModelScope.launch {
            filesRepo.importFromUri(uri, _filesCurrentPath.value)
                .onSuccess { name ->
                    _filesMessage.value = "Importado: $name"
                    refreshFiles()
                    pushNotification("Arquivo importado", "'$name' adicionado ao RAT Files.", NotificationCategory.FILES, OsScreen.FILES)
                }
                .onFailure { _filesMessage.value = it.localizedMessage ?: "Erro ao importar arquivo." }
        }
    }

    fun clearFilesMessage() {
        _filesMessage.value = null
    }

    // Music Actions
    fun selectTrack(index: Int, autoPlay: Boolean = true) {
        val list = _tracks.value
        if (list.isEmpty()) return
        val safeIdx = index.coerceIn(0, list.lastIndex)
        val track = list[safeIdx]
        stopMusicTimer()
        _musicState.update {
            it.copy(
                currentTrackIndex = safeIdx,
                elapsedSec = 0,
                durationSec = track.durationSec.coerceAtLeast(1),
                isPlaying = autoPlay,
                statusMessage = null,
            )
        }
        if (autoPlay) {
            playCurrentTrackFrom(0)
        } else {
            audioEngine.stop()
        }
    }

    fun togglePlayPause() {
        val state = _musicState.value
        if (state.isPlaying) {
            audioEngine.pause()
            stopMusicTimer()
            _musicState.update { it.copy(isPlaying = false) }
        } else {
            val startAt = if (state.elapsedSec >= state.durationSec) 0 else state.elapsedSec
            _musicState.update { it.copy(isPlaying = true, elapsedSec = startAt, statusMessage = null) }
            playCurrentTrackFrom(startAt)
        }
    }

    private fun playCurrentTrackFrom(startSec: Int) {
        val track = _tracks.value.getOrNull(_musicState.value.currentTrackIndex) ?: return
        audioEngine.setVolume(_musicState.value.volume)
        audioEngine.setEqPreset(preferences.value.eqPreset)
        audioEngine.play(
            track = track,
            startSec = startSec,
            onError = { msg ->
                viewModelScope.launch {
                    stopMusicTimer()
                    _musicState.update { it.copy(isPlaying = false, statusMessage = msg) }
                }
            },
            onComplete = {
                viewModelScope.launch { nextTrack() }
            },
        )
        startMusicTimer()
    }

    private fun startMusicTimer() {
        stopMusicTimer()
        musicTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                val state = _musicState.value
                if (!state.isPlaying) break
                val next = state.elapsedSec + 1
                if (next >= state.durationSec) {
                    if (state.repeatEnabled || state.shuffleEnabled) {
                        nextTrack()
                    } else {
                        audioEngine.stop()
                        _musicState.update { it.copy(isPlaying = false, elapsedSec = state.durationSec) }
                        break
                    }
                } else {
                    _musicState.update { it.copy(elapsedSec = next) }
                }
            }
        }
    }

    private fun stopMusicTimer() {
        musicTimerJob?.cancel()
        musicTimerJob = null
    }

    fun seekMusic(sec: Int) {
        val state = _musicState.value
        val clamped = sec.coerceIn(0, state.durationSec)
        val track = _tracks.value.getOrNull(state.currentTrackIndex) ?: return
        _musicState.update { it.copy(elapsedSec = clamped) }
        audioEngine.seekTo(
            track = track,
            sec = clamped,
            wasPlaying = state.isPlaying,
            onError = { msg ->
                viewModelScope.launch { _musicState.update { it.copy(isPlaying = false, statusMessage = msg) } }
            },
            onComplete = { viewModelScope.launch { nextTrack() } },
        )
    }

    fun nextTrack() {
        val list = _tracks.value
        if (list.isEmpty()) return
        val state = _musicState.value
        val nextIdx = if (state.shuffleEnabled && list.size > 1) {
            generateSequence { Random.nextInt(list.size) }.first { it != state.currentTrackIndex }
        } else {
            (state.currentTrackIndex + 1) % list.size
        }
        selectTrack(nextIdx, autoPlay = state.isPlaying)
    }

    fun prevTrack() {
        val state = _musicState.value
        if (state.elapsedSec > 4) {
            seekMusic(0)
            return
        }
        val list = _tracks.value
        if (list.isEmpty()) return
        val prevIdx = if (state.currentTrackIndex == 0) list.lastIndex else state.currentTrackIndex - 1
        selectTrack(prevIdx, autoPlay = state.isPlaying)
    }

    fun setMusicVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _musicState.update { it.copy(volume = v) }
        audioEngine.setVolume(v)
    }

    fun toggleShuffle() {
        _musicState.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun toggleRepeat() {
        _musicState.update { it.copy(repeatEnabled = !it.repeatEnabled) }
    }

    fun setEqPreset(preset: EqPreset) {
        audioEngine.setEqPreset(preset)
        viewModelScope.launch { prefsRepo.setEqPreset(preset) }
    }

    fun importAudioUri(uri: Uri) {
        viewModelScope.launch {
            val (name, durationSec) = withContext(Dispatchers.IO) {
                val resolver = appContext.contentResolver
                val displayName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: "Áudio local"
                val durMs = runCatching {
                    val mmr = MediaMetadataRetriever()
                    mmr.setDataSource(appContext, uri)
                    val ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 180_000L
                    mmr.release()
                    ms
                }.getOrDefault(180_000L)
                Pair(displayName.substringBeforeLast('.'), (durMs / 1000L).toInt().coerceAtLeast(1))
            }
            val newTrack = TrackItem(
                id = UUID.randomUUID().toString(),
                title = name,
                artist = "Arquivo do Dispositivo",
                durationSec = durationSec,
                baseFreqHz = 0.0,
                secondaryFreqHz = 0.0,
                isCustomLocalFile = true,
                localUri = uri.toString(),
            )
            _tracks.update { it + newTrack }
            selectTrack(_tracks.value.lastIndex, autoPlay = true)
            pushNotification("Faixa carregada", "'$name' adicionada ao RAT Music.", NotificationCategory.MEDIA, OsScreen.MUSIC)
        }
    }

    // Calculator Actions
    fun onCalcAppend(token: String) {
        _calcExpression.update { it + token }
        updateCalcPreview()
    }

    fun onCalcBackspace() {
        _calcExpression.update { if (it.isNotEmpty()) it.dropLast(1) else "" }
        updateCalcPreview()
    }

    fun onCalcClear() {
        _calcExpression.value = ""
        _calcPreview.value = ""
    }

    fun onCalcSetExpression(expr: String) {
        _calcExpression.value = expr
        updateCalcPreview()
    }

    fun onCalcToggleScientific() {
        _calcScientific.update { !it }
    }

    fun onCalcEquals() {
        val expr = _calcExpression.value.trim()
        if (expr.isBlank()) return
        val evaluated = MathEvaluator.evaluate(expr)
        evaluated.onSuccess { value ->
            val formatted = MathEvaluator.formatResult(value)
            val entry = CalcHistoryItem(
                id = UUID.randomUUID().toString(),
                expression = expr,
                result = formatted,
                timestampLabel = shortTimeFormat.format(Date()),
            )
            viewModelScope.launch { prefsRepo.addCalcHistory(entry) }
            _calcExpression.value = formatted
            _calcPreview.value = ""
        }.onFailure { err ->
            _calcPreview.value = err.localizedMessage ?: "Erro"
        }
    }

    fun clearCalcHistory() {
        viewModelScope.launch {
            prefsRepo.clearCalcHistory()
            _statusBanner.value = "Histórico da calculadora limpo."
        }
    }

    private fun updateCalcPreview() {
        val expr = _calcExpression.value.trim()
        if (expr.isBlank()) {
            _calcPreview.value = ""
            return
        }
        val eval = MathEvaluator.evaluate(expr)
        _calcPreview.value = eval.getOrNull()?.let { MathEvaluator.formatResult(it) }.orEmpty()
    }

    // AI Assistant Actions (via AiRepository -> PlaceholderAiRepository)
    fun sendAiMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isBlank() || _aiUiState.value is AiUiState.Thinking) return
        val userMsg = ChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean,
            timestampLabel = shortTimeFormat.format(Date()),
        )
        _chatMessages.update { it + userMsg }
        _aiUiState.value = AiUiState.Thinking

        viewModelScope.launch {
            val reply = aiRepository.ask(clean, _telemetry.value)
            val botMsg = ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = reply,
                timestampLabel = shortTimeFormat.format(Date()),
                isSampleNotice = !aiRepository.isLiveAiEnabled,
            )
            _chatMessages.update { it + botMsg }
            _aiUiState.value = AiUiState.Idle
        }
    }

    fun clearAiChat() {
        _chatMessages.value = listOf(
            ChatMessage(
                id = UUID.randomUUID().toString(),
                isUser = false,
                text = "Conversa reiniciada. O RAT AI está operando em modo demonstração local (Firebase AI Logic desativado).",
                timestampLabel = shortTimeFormat.format(Date()),
                isSampleNotice = true,
            )
        )
    }

    // Settings Actions
    fun setAccentPreset(preset: AccentPreset) {
        viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    }

    fun setHoloEffects(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHoloEffects(enabled) }
    }

    fun setClock24Hour(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setClock24Hour(enabled) }
    }

    fun setClockSeconds(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setClockSeconds(enabled) }
    }

    fun setUseCelsius(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUseCelsius(enabled) }
    }

    fun setCompactGrid(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setCompactGrid(enabled) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticFeedback(enabled) }
    }

    fun setFocusMode(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFocusMode(enabled) }
        pushNotification(
            title = if (enabled) "Modo Foco ativado" else "Modo Foco desativado",
            message = if (enabled) "Alertas não essenciais serão silenciados." else "Todos os alertas do sistema foram restaurados.",
            category = NotificationCategory.SYSTEM,
        )
    }

    fun setAutoRefreshWeather(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoRefreshWeather(enabled) }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            prefsRepo.resetAllPreferences()
            _statusBanner.value = "Preferências restauradas para o padrão RAT OS."
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopMusicTimer()
        audioEngine.release()
    }
}
