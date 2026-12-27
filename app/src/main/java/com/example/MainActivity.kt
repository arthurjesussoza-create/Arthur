package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.OsScreen
import com.example.ui.components.HolographicBackdrop
import com.example.ui.components.NotificationShadeOverlay
import com.example.ui.components.OsFloatingDock
import com.example.ui.components.OsNavRail
import com.example.ui.screens.AiScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DevicePanelScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstallerScreen
import com.example.ui.screens.MusicScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.RatOsTheme
import com.example.viewmodel.RatOsViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(ObsidianVoid.toArgb()),
        )
        setContent {
            val vm: RatOsViewModel = viewModel()
            val preferences by vm.preferences.collectAsStateWithLifecycle()

            RatOsTheme(accentPreset = preferences.accentPreset) {
                RatOsAppRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun RatOsAppRoot(vm: RatOsViewModel) {
    val currentScreen by vm.currentScreen.collectAsStateWithLifecycle()
    val shadeOpen by vm.notificationShadeOpen.collectAsStateWithLifecycle()
    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val now by vm.now.collectAsStateWithLifecycle()
    val telemetry by vm.telemetry.collectAsStateWithLifecycle()
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val cityResults by vm.cityResults.collectAsStateWithLifecycle()
    val isSearchingCity by vm.isSearchingCity.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val searchQuery by vm.homeSearchQuery.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()

    val bookmarks by vm.bookmarks.collectAsStateWithLifecycle()
    val browserHistory by vm.browserHistory.collectAsStateWithLifecycle()
    val pendingBrowserUrl by vm.browserPendingUrl.collectAsStateWithLifecycle()

    val filesPath by vm.filesCurrentPath.collectAsStateWithLifecycle()
    val filesEntries by vm.filesEntries.collectAsStateWithLifecycle()
    val filesSort by vm.filesSortMode.collectAsStateWithLifecycle()
    val filesGrid by vm.filesGridView.collectAsStateWithLifecycle()
    val filesMsg by vm.filesMessage.collectAsStateWithLifecycle()

    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val musicState by vm.musicState.collectAsStateWithLifecycle()

    val calcExpr by vm.calcExpression.collectAsStateWithLifecycle()
    val calcPreview by vm.calcPreview.collectAsStateWithLifecycle()
    val calcScientific by vm.calcScientific.collectAsStateWithLifecycle()
    val calcHistory by vm.calcHistory.collectAsStateWithLifecycle()

    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()
    val aiState by vm.aiUiState.collectAsStateWithLifecycle()

    val apkInstallStatus by vm.apkInstallStatus.collectAsStateWithLifecycle()
    val canInstallUnknownApps by vm.canInstallUnknownApps.collectAsStateWithLifecycle()
    val stagedApkCacheBytes by vm.stagedApkCacheBytes.collectAsStateWithLifecycle()
    val installerHistory by vm.installerHistory.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearStatusBanner()
        }
    }

    HolographicBackdrop(holoEnabled = preferences.holoEffectsEnabled) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = if (useRail) innerPadding.calculateBottomPadding() else 0.dp)
                ) {
                    if (useRail) {
                        OsNavRail(
                            currentScreen = currentScreen,
                            notificationCount = notifications.size,
                            onNavigate = vm::openScreen,
                            onOpenNotifications = { vm.toggleNotificationShade(true) },
                        )
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                (fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.96f))
                                    .togetherWith(fadeOut(tween(150)))
                            },
                            label = "os_screen_transition",
                        ) { screen ->
                            when (screen) {
                                OsScreen.HOME -> HomeScreen(
                                    now = now,
                                    preferences = preferences,
                                    telemetry = telemetry,
                                    weatherState = weatherState,
                                    cityResults = cityResults,
                                    isSearchingCity = isSearchingCity,
                                    notificationCount = notifications.size,
                                    searchQuery = searchQuery,
                                    localFiles = filesEntries,
                                    tracks = tracks,
                                    musicState = musicState,
                                    onSearchQueryChange = vm::updateHomeSearch,
                                    onOpenScreen = vm::openScreen,
                                    onOpenNotifications = { vm.toggleNotificationShade(true) },
                                    onLaunchBrowserSearch = { q ->
                                        vm.launchBrowserWithUrl(vm.normalizeUrl(q))
                                    },
                                    onRefreshWeatherGps = vm::refreshWeatherFromGps,
                                    onSearchCities = vm::searchCities,
                                    onSelectCity = vm::selectCity,
                                    onToggleMusic = vm::togglePlayPause,
                                    onLaunchPlayStore = vm::launchPlayStore,
                                    onLaunchYouTube = vm::launchYouTube,
                                )

                                OsScreen.DEVICE -> DevicePanelScreen(
                                    telemetry = telemetry,
                                    onBack = vm::goHome,
                                    onRefresh = vm::refreshTelemetryNow,
                                    onClearCache = vm::clearAppCache,
                                )

                                OsScreen.BROWSER -> BrowserScreen(
                                    pendingUrl = pendingBrowserUrl,
                                    bookmarks = bookmarks,
                                    history = browserHistory,
                                    onConsumePendingUrl = vm::consumePendingBrowserUrl,
                                    normalizeUrl = vm::normalizeUrl,
                                    onAddBookmark = vm::addBookmark,
                                    onRemoveBookmark = vm::removeBookmark,
                                    onRecordHistory = vm::recordBrowserHistory,
                                    onClearHistory = vm::clearBrowserHistory,
                                    onBackToOs = vm::goHome,
                                )

                                OsScreen.FILES -> FilesScreen(
                                    currentPath = filesPath,
                                    entries = filesEntries,
                                    sortMode = filesSort,
                                    gridView = filesGrid,
                                    message = filesMsg,
                                    telemetry = telemetry,
                                    onClearMessage = vm::clearFilesMessage,
                                    onNavigateFolder = vm::refreshFiles,
                                    onNavigateUp = vm::navigateFilesUp,
                                    onSetSortMode = vm::setFileSortMode,
                                    onToggleGridView = vm::toggleFilesGridView,
                                    onCreateFolder = vm::createFolder,
                                    onSaveTextFile = vm::saveTextFile,
                                    onReadFileContent = vm::readFileContent,
                                    onGetAbsolutePath = vm::getFileAbsolutePath,
                                    onDeleteEntry = vm::deleteFileEntry,
                                    onRenameEntry = vm::renameFileEntry,
                                    onDuplicateEntry = vm::duplicateFileEntry,
                                    onImportUri = vm::importFileUri,
                                    onBackToOs = vm::goHome,
                                )

                                OsScreen.MUSIC -> MusicScreen(
                                    tracks = tracks,
                                    musicState = musicState,
                                    eqPreset = preferences.eqPreset,
                                    onSelectTrack = { idx -> vm.selectTrack(idx, autoPlay = true) },
                                    onTogglePlay = vm::togglePlayPause,
                                    onPrev = vm::prevTrack,
                                    onNext = vm::nextTrack,
                                    onSeek = vm::seekMusic,
                                    onVolumeChange = vm::setMusicVolume,
                                    onToggleShuffle = vm::toggleShuffle,
                                    onToggleRepeat = vm::toggleRepeat,
                                    onSelectEq = vm::setEqPreset,
                                    onImportAudio = vm::importAudioUri,
                                    onBackToOs = vm::goHome,
                                )

                                OsScreen.CALCULATOR -> CalculatorScreen(
                                    expression = calcExpr,
                                    preview = calcPreview,
                                    scientific = calcScientific,
                                    hapticEnabled = preferences.hapticFeedback,
                                    history = calcHistory,
                                    onAppend = vm::onCalcAppend,
                                    onBackspace = vm::onCalcBackspace,
                                    onClear = vm::onCalcClear,
                                    onEquals = vm::onCalcEquals,
                                    onToggleScientific = vm::onCalcToggleScientific,
                                    onSelectHistoryExpression = vm::onCalcSetExpression,
                                    onClearHistory = vm::clearCalcHistory,
                                    onBackToOs = vm::goHome,
                                )

                                OsScreen.AI -> AiScreen(
                                    isLiveAiEnabled = vm.isLiveAiEnabled,
                                    messages = chatMessages,
                                    aiState = aiState,
                                    onSendMessage = vm::sendAiMessage,
                                    onClearChat = vm::clearAiChat,
                                    onBackToOs = vm::goHome,
                                )

                                OsScreen.INSTALLER -> InstallerScreen(
                                    status = apkInstallStatus,
                                    canInstallUnknownApps = canInstallUnknownApps,
                                    stagedCacheBytes = stagedApkCacheBytes,
                                    history = installerHistory,
                                    onSelectApkUri = vm::inspectApkUri,
                                    onRefreshPermission = vm::refreshInstallerPermission,
                                    onRequestUnknownSourcesIntent = vm::buildUnknownSourcesSettingsIntent,
                                    onBuildInstallIntent = vm::buildApkInstallIntent,
                                    onInstallStarted = vm::markApkInstalling,
                                    onInstallResult = vm::onApkInstallActivityResult,
                                    onVerifyPackage = vm::verifyInstalledApk,
                                    onClearStagedCache = vm::clearStagedApkCache,
                                    onResetStatus = vm::resetInstallerStatus,
                                    onBackToOs = vm::goHome,
                                )

                                OsScreen.SETTINGS -> SettingsScreen(
                                    preferences = preferences,
                                    telemetry = telemetry,
                                    onAccentChange = vm::setAccentPreset,
                                    onToggleHolo = vm::setHoloEffects,
                                    onToggle24h = vm::setClock24Hour,
                                    onToggleSeconds = vm::setClockSeconds,
                                    onToggleCelsius = vm::setUseCelsius,
                                    onToggleCompactGrid = vm::setCompactGrid,
                                    onToggleHaptic = vm::setHapticFeedback,
                                    onToggleFocus = vm::setFocusMode,
                                    onToggleAutoWeather = vm::setAutoRefreshWeather,
                                    onClearBrowserHistory = vm::clearBrowserHistory,
                                    onClearCalcHistory = vm::clearCalcHistory,
                                    onClearCache = vm::clearAppCache,
                                    onResetAll = vm::resetAllSettings,
                                    onBackToOs = vm::goHome,
                                )
                            }
                        }

                        if (!useRail) {
                            OsFloatingDock(
                                currentScreen = currentScreen,
                                onNavigate = vm::openScreen,
                                modifier = Modifier.align(Alignment.BottomCenter),
                            )
                        }
                    }
                }
            }

            NotificationShadeOverlay(
                visible = shadeOpen,
                notifications = notifications,
                telemetry = telemetry,
                preferences = preferences,
                onDismissShade = { vm.toggleNotificationShade(false) },
                onDismissNotification = vm::dismissNotification,
                onClearAll = vm::clearAllNotifications,
                onOpenScreen = vm::openScreen,
                onToggleHolo = { vm.setHoloEffects(!preferences.holoEffectsEnabled) },
                onToggleFocus = { vm.setFocusMode(!preferences.focusMode) },
                onToggleCompactGrid = { vm.setCompactGrid(!preferences.compactGrid) },
            )
        }
    }
}
