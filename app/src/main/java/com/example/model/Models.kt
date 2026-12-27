package com.example.model

import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AccentPreset

enum class OsScreen(val routeId: String, val title: String) {
    HOME("home", "RAT OS"),
    BROWSER("browser", "RAT Browser"),
    FILES("files", "RAT Files"),
    MUSIC("music", "RAT Music"),
    CALCULATOR("calculator", "RAT Calculator"),
    AI("ai", "RAT AI"),
    INSTALLER("installer", "RAT Installer"),
    SETTINGS("settings", "RAT Settings"),
    DEVICE("device", "Painel do Dispositivo"),
}

sealed interface OsAppAction {
    data class Internal(val screen: OsScreen) : OsAppAction
    data object PlayStore : OsAppAction
    data object YouTube : OsAppAction
}

data class OsAppIcon(
    val action: OsAppAction,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val tag: String,
    val badge: String? = null,
)

data class ApkPackageInfo(
    val fileName: String,
    val stagedFilePath: String,
    val fileSizeBytes: Long,
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int?,
    val targetSdk: Int?,
    val requestedPermissions: List<String>,
    val iconDrawable: android.graphics.drawable.Drawable? = null,
    val alreadyInstalledVersion: String? = null,
)

sealed interface ApkInstallStatus {
    data object Idle : ApkInstallStatus
    data object Inspecting : ApkInstallStatus
    data class Ready(val info: ApkPackageInfo) : ApkInstallStatus
    data class PermissionRequired(val info: ApkPackageInfo) : ApkInstallStatus
    data class Installing(val info: ApkPackageInfo) : ApkInstallStatus
    data class Success(val message: String, val packageName: String) : ApkInstallStatus
    data class Cancelled(val message: String) : ApkInstallStatus
    data class Error(val message: String) : ApkInstallStatus
}

data class InstallerHistoryItem(
    val id: String,
    val appName: String,
    val packageName: String,
    val versionLabel: String,
    val outcomeLabel: String,
    val isSuccess: Boolean,
    val timestampLabel: String,
)

enum class NotificationCategory { SYSTEM, WEATHER, MEDIA, FILES, SECURITY }

data class OsNotification(
    val id: String,
    val title: String,
    val message: String,
    val timestampLabel: String,
    val category: NotificationCategory,
    val actionScreen: OsScreen? = null,
    val dismissible: Boolean = true,
)

data class OsPreferences(
    val accentPreset: AccentPreset = AccentPreset.NEON_BLUE,
    val holoEffectsEnabled: Boolean = true,
    val use24HourClock: Boolean = true,
    val showClockSeconds: Boolean = true,
    val useCelsius: Boolean = true,
    val compactGrid: Boolean = false,
    val hapticFeedback: Boolean = true,
    val focusMode: Boolean = false,
    val autoRefreshWeather: Boolean = true,
    val weatherCityQuery: String = "",
    val weatherLat: Double? = null,
    val weatherLon: Double? = null,
    val weatherCityName: String = "",
    val browserHomeDemoMode: Boolean = true,
    val eqPreset: EqPreset = EqPreset.FLAT,
)

enum class EqPreset(val key: String, val label: String) {
    FLAT("flat", "Equilibrado"),
    BASS("bass", "Sub Grave"),
    CRYSTAL("crystal", "Cristal"),
    NEON("neon", "Synth Neon");

    companion object {
        fun fromKey(key: String): EqPreset =
            entries.firstOrNull { it.key == key } ?: FLAT
    }
}

sealed interface WeatherUiState {
    data object Unavailable : WeatherUiState
    data object PermissionNeeded : WeatherUiState
    data object Loading : WeatherUiState
    data class Success(
        val locationName: String,
        val temperatureC: Double,
        val apparentTempC: Double,
        val humidityPercent: Int?,
        val windSpeedKmh: Double?,
        val weatherCode: Int,
        val conditionLabel: String,
        val updatedAtLabel: String,
        val isFromGps: Boolean,
    ) : WeatherUiState

    data class Error(val message: String) : WeatherUiState
}

data class DeviceTelemetry(
    // Conceptual profile explicitly separated from real values
    val conceptualRamTotalGb: Double = 8.0,
    val conceptualStorageTotalGb: Double = 250.0,
    // Real hardware metrics from Android APIs (nullable if unavailable)
    val realRamTotalBytes: Long? = null,
    val realRamAvailableBytes: Long? = null,
    val realStorageTotalBytes: Long? = null,
    val realStorageAvailableBytes: Long? = null,
    val realBatteryPercent: Int? = null,
    val realBatteryCharging: Boolean? = null,
    val realBatteryTempC: Float? = null,
    val realCpuCores: Int = 1,
    val realAbi: String = "Desconhecido",
    val realAndroidVersion: String = "Desconhecido",
    val realApiLevel: Int = 0,
    val realManufacturer: String = "Desconhecido",
    val realModel: String = "Desconhecido",
    val realSecurityPatch: String = "Indisponível",
    val realNetworkLabel: String = "Indisponível",
    val realNetworkConnected: Boolean = false,
    val realJvmUsedBytes: Long = 0L,
    val realJvmMaxBytes: Long = 1L,
    val realCacheBytes: Long = 0L,
    val realScreenMetrics: String = "Desconhecido",
    val updatedAtLabel: String = "--:--:--",
    val ramHistory: List<Float> = emptyList(),
)

data class BrowserBookmark(
    val id: String,
    val title: String,
    val url: String,
)

data class CalcHistoryItem(
    val id: String,
    val expression: String,
    val result: String,
    val timestampLabel: String,
)

data class FileEntry(
    val name: String,
    val relativePath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val extension: String,
)

enum class FileSortMode(val label: String) {
    NAME("Nome"),
    DATE("Data"),
    SIZE("Tamanho"),
}

data class TrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val durationSec: Int,
    val baseFreqHz: Double,
    val secondaryFreqHz: Double,
    val isCustomLocalFile: Boolean = false,
    val localUri: String? = null,
)

data class MusicPlayerState(
    val currentTrackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val elapsedSec: Int = 0,
    val durationSec: Int = 180,
    val volume: Float = 0.72f,
    val shuffleEnabled: Boolean = false,
    val repeatEnabled: Boolean = true,
    val statusMessage: String? = null,
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val isSampleNotice: Boolean = false,
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Thinking : AiUiState
}
