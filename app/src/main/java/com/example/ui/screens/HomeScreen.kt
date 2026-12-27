package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceTelemetryProvider
import com.example.data.GeocodingResultDto
import com.example.model.DeviceTelemetry
import com.example.model.FileEntry
import com.example.model.MusicPlayerState
import com.example.model.OsAppAction
import com.example.model.OsAppIcon
import com.example.model.OsPreferences
import com.example.model.OsScreen
import com.example.model.TrackItem
import com.example.model.WeatherUiState
import com.example.ui.components.HoloCard
import com.example.ui.theme.LocalRatColors
import com.example.util.MathEvaluator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    now: Date,
    preferences: OsPreferences,
    telemetry: DeviceTelemetry,
    weatherState: WeatherUiState,
    cityResults: List<GeocodingResultDto>,
    isSearchingCity: Boolean,
    notificationCount: Int,
    searchQuery: String,
    localFiles: List<FileEntry>,
    tracks: List<TrackItem>,
    musicState: MusicPlayerState,
    onSearchQueryChange: (String) -> Unit,
    onOpenScreen: (OsScreen) -> Unit,
    onOpenNotifications: () -> Unit,
    onLaunchBrowserSearch: (String) -> Unit,
    onRefreshWeatherGps: () -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (GeocodingResultDto) -> Unit,
    onToggleMusic: () -> Unit,
    onLaunchPlayStore: () -> Unit,
    onLaunchYouTube: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    var showCityDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRefreshWeatherGps()
        } else {
            showCityDialog = true
        }
    }

    val apps = remember {
        listOf(
            OsAppIcon(OsAppAction.PlayStore, "Play Store", "Google Oficial", Icons.Rounded.Shop, "app_play_store", badge = "OFICIAL"),
            OsAppIcon(OsAppAction.YouTube, "YouTube", "Vídeos Oficiais", Icons.Rounded.SmartDisplay, "app_youtube", badge = "OFICIAL"),
            OsAppIcon(OsAppAction.Internal(OsScreen.INSTALLER), "RAT Installer", "Gerenciar APKs", Icons.Rounded.InstallMobile, "app_installer", badge = "APK"),
            OsAppIcon(OsAppAction.Internal(OsScreen.BROWSER), "RAT Browser", "Web & Demo", Icons.Rounded.Public, "app_browser"),
            OsAppIcon(OsAppAction.Internal(OsScreen.FILES), "RAT Files", "Arquivos", Icons.Rounded.Folder, "app_files"),
            OsAppIcon(OsAppAction.Internal(OsScreen.MUSIC), "RAT Music", "Áudio Synth", Icons.Rounded.MusicNote, "app_music"),
            OsAppIcon(OsAppAction.Internal(OsScreen.CALCULATOR), "Calculator", "Científica", Icons.Rounded.Calculate, "app_calculator"),
            OsAppIcon(OsAppAction.Internal(OsScreen.AI), "RAT AI", "Assistente", Icons.Rounded.AutoAwesome, "app_ai"),
            OsAppIcon(OsAppAction.Internal(OsScreen.DEVICE), "Dispositivo", "8GB / 250GB", Icons.Rounded.Memory, "app_device"),
            OsAppIcon(OsAppAction.Internal(OsScreen.SETTINGS), "Settings", "Sistema", Icons.Rounded.Settings, "app_settings"),
        )
    }

    fun triggerOpen(screen: OsScreen) {
        if (preferences.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        onOpenScreen(screen)
    }

    fun triggerAppAction(action: OsAppAction) {
        if (preferences.hapticFeedback) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        when (action) {
            is OsAppAction.Internal -> onOpenScreen(action.screen)
            is OsAppAction.PlayStore -> onLaunchPlayStore()
            is OsAppAction.YouTube -> onLaunchYouTube()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        val isWide = maxWidth >= 680.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = if (isWide) 1120.dp else 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 112.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HomeStatusHeader(
                    telemetry = telemetry,
                    notificationCount = notificationCount,
                    onOpenNotifications = onOpenNotifications,
                    onOpenSettings = { triggerOpen(OsScreen.SETTINGS) },
                    onOpenDevice = { triggerOpen(OsScreen.DEVICE) },
                )
            }

            if (isWide) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            ClockHeroWidget(now = now, preferences = preferences)
                            WeatherHoloWidget(
                                weatherState = weatherState,
                                useCelsius = preferences.useCelsius,
                                onRequestGps = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                        )
                                    )
                                },
                                onOpenCitySearch = { showCityDialog = true },
                                onRefresh = onRefreshWeatherGps,
                            )
                            DeviceSummaryWidget(
                                telemetry = telemetry,
                                onClick = { triggerOpen(OsScreen.DEVICE) },
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            UnifiedSearchSection(
                                query = searchQuery,
                                onQueryChange = onSearchQueryChange,
                                apps = apps,
                                files = localFiles,
                                tracks = tracks,
                                onOpenScreen = ::triggerOpen,
                                onAppAction = ::triggerAppAction,
                                onLaunchBrowserSearch = onLaunchBrowserSearch,
                            )
                            AppLauncherGrid(
                                apps = apps,
                                compact = preferences.compactGrid,
                                columns = if (preferences.compactGrid) 5 else 4,
                                onAppAction = ::triggerAppAction,
                            )
                            if (musicState.isPlaying || musicState.elapsedSec > 0) {
                                MiniMusicWidget(
                                    track = tracks.getOrNull(musicState.currentTrackIndex),
                                    musicState = musicState,
                                    onTogglePlay = onToggleMusic,
                                    onOpenMusic = { triggerOpen(OsScreen.MUSIC) },
                                )
                            }
                        }
                    }
                }
            } else {
                item { ClockHeroWidget(now = now, preferences = preferences) }
                item {
                    UnifiedSearchSection(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        apps = apps,
                        files = localFiles,
                        tracks = tracks,
                        onOpenScreen = ::triggerOpen,
                        onAppAction = ::triggerAppAction,
                        onLaunchBrowserSearch = onLaunchBrowserSearch,
                    )
                }
                item {
                    WeatherHoloWidget(
                        weatherState = weatherState,
                        useCelsius = preferences.useCelsius,
                        onRequestGps = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                )
                            )
                        },
                        onOpenCitySearch = { showCityDialog = true },
                        onRefresh = onRefreshWeatherGps,
                    )
                }
                item {
                    DeviceSummaryWidget(
                        telemetry = telemetry,
                        onClick = { triggerOpen(OsScreen.DEVICE) },
                    )
                }
                item {
                    AppLauncherGrid(
                        apps = apps,
                        compact = preferences.compactGrid,
                        columns = if (preferences.compactGrid) 4 else 3,
                        onAppAction = ::triggerAppAction,
                    )
                }
                if (musicState.isPlaying || musicState.elapsedSec > 0) {
                    item {
                        MiniMusicWidget(
                            track = tracks.getOrNull(musicState.currentTrackIndex),
                            musicState = musicState,
                            onTogglePlay = onToggleMusic,
                            onOpenMusic = { triggerOpen(OsScreen.MUSIC) },
                        )
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        CitySearchDialog(
            results = cityResults,
            isSearching = isSearchingCity,
            onSearch = onSearchCities,
            onSelect = { city ->
                onSelectCity(city)
                showCityDialog = false
            },
            onDismiss = { showCityDialog = false },
        )
    }
}

@Composable
private fun HomeStatusHeader(
    telemetry: DeviceTelemetry,
    notificationCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDevice: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onOpenDevice,
            shape = RoundedCornerShape(50),
            color = primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("home_os_badge"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ratColors.online)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RAT OS",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                    color = primary,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Real network & battery status pill
        Surface(
            onClick = onOpenDevice,
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.testTag("home_status_pill"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (telemetry.realNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = telemetry.realNetworkLabel,
                    tint = if (telemetry.realNetworkConnected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Icon(
                    imageVector = if (telemetry.realBatteryCharging == true) {
                        Icons.Rounded.BatteryChargingFull
                    } else Icons.Rounded.BatteryStd,
                    contentDescription = "Bateria",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = telemetry.realBatteryPercent?.let { "$it%" } ?: "--",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        IconButton(
            onClick = onOpenNotifications,
            modifier = Modifier.testTag("open_notifications_button"),
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = "Abrir notificações",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
                if (notificationCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                }
            }
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("home_settings_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = "Configurações",
                tint = MaterialTheme.colorScheme.onBackground,
            )
        }
    }
}

@Composable
private fun ClockHeroWidget(
    now: Date,
    preferences: OsPreferences,
) {
    val primary = MaterialTheme.colorScheme.primary
    val locale = remember { Locale("pt", "BR") }
    val timePattern = if (preferences.use24HourClock) "HH:mm" else "hh:mm"
    val timeStr = remember(now, timePattern) { SimpleDateFormat(timePattern, locale).format(now) }
    val secStr = remember(now) { SimpleDateFormat("ss", locale).format(now) }
    val amPmStr = remember(now, preferences.use24HourClock) {
        if (preferences.use24HourClock) "" else SimpleDateFormat("a", locale).format(now).uppercase()
    }
    val dateStr = remember(now) {
        SimpleDateFormat("EEEE, d 'de' MMMM 'de' yyyy", locale)
            .format(now)
            .replaceFirstChar { it.uppercase() }
    }

    HoloCard(
        cornerRadius = 26.dp,
        backgroundAlpha = 0.62f,
        modifier = Modifier.fillMaxWidth().testTag("home_clock_widget"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.12f),
                            Color.Transparent,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f),
                        )
                    )
                )
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = "TEMPO SINCRONIZADO",
                style = MaterialTheme.typography.labelSmall,
                color = primary.copy(alpha = 0.85f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (preferences.showClockSeconds) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = secStr,
                        style = MaterialTheme.typography.headlineLarge,
                        color = primary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (amPmStr.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = amPmStr,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateStr,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun UnifiedSearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    apps: List<OsAppIcon>,
    files: List<FileEntry>,
    tracks: List<TrackItem>,
    onOpenScreen: (OsScreen) -> Unit,
    onAppAction: (OsAppAction) -> Unit,
    onLaunchBrowserSearch: (String) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val matchingApps = remember(query, apps) {
        if (query.isBlank()) emptyList()
        else apps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.subtitle.contains(query, ignoreCase = true)
        }
    }
    val matchingFiles = remember(query, files) {
        if (query.length < 2) emptyList()
        else files.filter { it.name.contains(query, ignoreCase = true) }.take(3)
    }
    val matchingTracks = remember(query, tracks) {
        if (query.length < 2) emptyList()
        else tracks.filter { it.title.contains(query, ignoreCase = true) }.take(2)
    }
    val quickMath = remember(query) {
        if (query.any { it in "+-*/×÷^" } && query.any { it.isDigit() }) {
            MathEvaluator.evaluate(query).getOrNull()?.let { MathEvaluator.formatResult(it) }
        } else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    "Pesquisar apps, cálculos, arquivos ou web…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Pesquisar",
                    tint = primary,
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Limpar pesquisa",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(22.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.68f),
                focusedBorderColor = primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                cursorColor = primary,
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    if (query.isNotBlank()) {
                        onLaunchBrowserSearch(query)
                    }
                }
            ),
            modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
        )

        AnimatedVisibility(visible = query.isNotBlank()) {
            HoloCard(cornerRadius = 18.dp, backgroundAlpha = 0.88f) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (quickMath != null) {
                        SearchResultRow(
                            icon = Icons.Rounded.Calculate,
                            title = "= $quickMath",
                            subtitle = "Abrir na RAT Calculator",
                            onClick = { onOpenScreen(OsScreen.CALCULATOR) },
                        )
                    }
                    matchingApps.forEach { app ->
                        SearchResultRow(
                            icon = app.icon,
                            title = app.label,
                            subtitle = app.subtitle,
                            onClick = { onAppAction(app.action) },
                        )
                    }
                    matchingFiles.forEach { file ->
                        SearchResultRow(
                            icon = Icons.Rounded.Folder,
                            title = file.name,
                            subtitle = "Arquivo local em RAT Files",
                            onClick = { onOpenScreen(OsScreen.FILES) },
                        )
                    }
                    matchingTracks.forEach { track ->
                        SearchResultRow(
                            icon = Icons.Rounded.MusicNote,
                            title = track.title,
                            subtitle = track.artist,
                            onClick = { onOpenScreen(OsScreen.MUSIC) },
                        )
                    }
                    SearchResultRow(
                        icon = Icons.Rounded.Public,
                        title = "Pesquisar \"$query\" na web",
                        subtitle = "Abrir no RAT Browser",
                        onClick = { onLaunchBrowserSearch(query) },
                    )
                    SearchResultRow(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Perguntar ao RAT AI",
                        subtitle = "Modo demonstração local",
                        onClick = { onOpenScreen(OsScreen.AI) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun WeatherHoloWidget(
    weatherState: WeatherUiState,
    useCelsius: Boolean,
    onRequestGps: () -> Unit,
    onOpenCitySearch: () -> Unit,
    onRefresh: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary

    HoloCard(
        cornerRadius = 22.dp,
        backgroundAlpha = 0.72f,
        modifier = Modifier.fillMaxWidth().testTag("home_weather_widget"),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CLIMA EM TEMPO REAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenCitySearch,
                        modifier = Modifier.testTag("weather_city_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = "Buscar cidade",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("weather_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Atualizar clima",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            when (weatherState) {
                is WeatherUiState.Loading -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = primary,
                        )
                        Text(
                            text = "Consultando estação meteorológica (Open-Meteo)…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                is WeatherUiState.Success -> {
                    val tempVal = if (useCelsius) weatherState.temperatureC else (weatherState.temperatureC * 9.0 / 5.0 + 32.0)
                    val feelVal = if (useCelsius) weatherState.apparentTempC else (weatherState.apparentTempC * 9.0 / 5.0 + 32.0)
                    val unit = if (useCelsius) "°C" else "°F"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (weatherState.weatherCode <= 1) Icons.Rounded.WbSunny else Icons.Rounded.WbCloudy,
                            contentDescription = weatherState.conditionLabel,
                            tint = primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${String.format(Locale("pt", "BR"), "%.1f", tempVal)}$unit",
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 30.sp),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "${weatherState.conditionLabel} · ${weatherState.locationName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Sensação ${String.format(Locale("pt", "BR"), "%.0f", feelVal)}$unit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        weatherState.humidityPercent?.let {
                            Text("Umidade $it%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        weatherState.windSpeedKmh?.let {
                            Text("Vento ${String.format(Locale("pt", "BR"), "%.0f", it)} km/h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Fonte real: Open-Meteo · Atualizado às ${weatherState.updatedAtLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary.copy(alpha = 0.72f),
                    )
                }

                is WeatherUiState.PermissionNeeded, is WeatherUiState.Unavailable, is WeatherUiState.Error -> {
                    val message = when (weatherState) {
                        is WeatherUiState.Error -> weatherState.message
                        is WeatherUiState.PermissionNeeded -> "Ative a localização ou busque uma cidade para exibir dados reais de clima."
                        else -> "Dados reais de clima indisponíveis no momento."
                    }
                    Text(
                        text = "Clima indisponível",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onRequestGps,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("weather_gps_button"),
                        ) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Usar GPS", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onOpenCitySearch,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.55f)),
                            modifier = Modifier.testTag("weather_search_city_cta"),
                        ) {
                            Text("Buscar cidade", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceSummaryWidget(
    telemetry: DeviceTelemetry,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current

    val realRamProgress = if (telemetry.realRamTotalBytes != null && telemetry.realRamAvailableBytes != null && telemetry.realRamTotalBytes > 0) {
        ((telemetry.realRamTotalBytes - telemetry.realRamAvailableBytes).toFloat() / telemetry.realRamTotalBytes).coerceIn(0f, 1f)
    } else 0f
    val realRamText = if (telemetry.realRamTotalBytes != null && telemetry.realRamAvailableBytes != null) {
        val used = telemetry.realRamTotalBytes - telemetry.realRamAvailableBytes
        "${DeviceTelemetryProvider.formatBytes(used)} / ${DeviceTelemetryProvider.formatBytes(telemetry.realRamTotalBytes)}"
    } else "Indisponível"

    val realStorageText = if (telemetry.realStorageTotalBytes != null && telemetry.realStorageAvailableBytes != null) {
        val used = telemetry.realStorageTotalBytes - telemetry.realStorageAvailableBytes
        "${DeviceTelemetryProvider.formatBytes(used)} / ${DeviceTelemetryProvider.formatBytes(telemetry.realStorageTotalBytes)}"
    } else "Indisponível"

    HoloCard(
        cornerRadius = 22.dp,
        backgroundAlpha = 0.72f,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().testTag("home_device_widget"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("PAINEL DO DISPOSITIVO", style = MaterialTheme.typography.labelMedium, color = primary)
                }
                Text("Detalhes →", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Conceptual profile box
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = ratColors.concept.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, ratColors.concept.copy(alpha = 0.35f)),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("PERFIL CONCEITUAL", style = MaterialTheme.typography.labelSmall, color = ratColors.concept)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("8 GB RAM", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("250 GB Capacidade", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                // Real device box
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    color = ratColors.online.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, ratColors.online.copy(alpha = 0.32f)),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("HARDWARE REAL", style = MaterialTheme.typography.labelSmall, color = ratColors.online)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(realRamText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(realStorageText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            LinearProgressIndicator(
                progress = { realRamProgress },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                color = primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun AppLauncherGrid(
    apps: List<OsAppIcon>,
    compact: Boolean,
    columns: Int,
    onAppAction: (OsAppAction) -> Unit,
) {
    val rows = remember(apps, columns) { apps.chunked(columns) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "MENU DE APLICATIVOS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "${apps.size} APPS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        rows.forEach { rowApps ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowApps.forEach { app ->
                    AppTile(
                        app = app,
                        compact = compact,
                        onClick = { onAppAction(app.action) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowApps.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AppTile(
    app: OsAppIcon,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current
    val tileTint = when (app.action) {
        is OsAppAction.PlayStore -> ratColors.online
        is OsAppAction.YouTube -> MaterialTheme.colorScheme.error
        is OsAppAction.Internal -> if (app.action.screen == OsScreen.INSTALLER) ratColors.warning else primary
    }

    HoloCard(
        cornerRadius = 18.dp,
        backgroundAlpha = 0.72f,
        accentColor = if (app.badge != null) tileTint else primary,
        onClick = onClick,
        modifier = modifier.testTag(app.tag),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (app.badge != null && !compact) {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 10.dp, topEnd = 17.dp),
                    color = tileTint.copy(alpha = 0.22f),
                    modifier = Modifier.align(Alignment.TopEnd),
                ) {
                    Text(
                        text = app.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                        color = tileTint,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = if (compact) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 40.dp else 46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    tileTint.copy(alpha = 0.30f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = app.icon,
                        contentDescription = app.label,
                        tint = tileTint,
                        modifier = Modifier.size(if (compact) 22.dp else 24.dp),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = if (compact) 11.sp else 12.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (!compact) {
                    Text(
                        text = app.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniMusicWidget(
    track: TrackItem?,
    musicState: MusicPlayerState,
    onTogglePlay: () -> Unit,
    onOpenMusic: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    HoloCard(
        cornerRadius = 20.dp,
        backgroundAlpha = 0.78f,
        onClick = onOpenMusic,
        modifier = Modifier.fillMaxWidth().testTag("home_mini_music"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = primary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track?.title ?: "RAT Music",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (musicState.isPlaying) "Reproduzindo agora" else "Pausado",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                )
            }
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("mini_music_play_button"),
            ) {
                Icon(
                    imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (musicState.isPlaying) "Pausar" else "Reproduzir",
                    tint = primary,
                )
            }
        }
    }
}

@Composable
private fun CitySearchDialog(
    results: List<GeocodingResultDto>,
    isSearching: Boolean,
    onSearch: (String) -> Unit,
    onSelect: (GeocodingResultDto) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text("Buscar cidade (clima real)", style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        if (it.trim().length >= 2) onSearch(it)
                    },
                    label = { Text("Ex: São Paulo, Lisboa, Curitiba") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("city_search_input"),
                )
                if (isSearching) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(results) { city ->
                        Surface(
                            onClick = { onSelect(city) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(city.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        listOfNotNull(city.admin1, city.country).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    if (!isSearching && results.isEmpty() && query.trim().length >= 2) {
                        item {
                            Text(
                                "Nenhuma cidade encontrada ou sem conexão.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(8.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (query.trim().length >= 2) onSearch(query) }) {
                Text("Pesquisar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar")
            }
        },
    )
}
