package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.model.DeviceTelemetry
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DeviceTelemetryProvider(private val context: Context) {

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale("pt", "BR"))

    fun snapshot(previousHistory: List<Float>): DeviceTelemetry {
        val (ramTotal, ramAvail) = readMemoryInfo()
        val (storageTotal, storageAvail) = readStorageInfo()
        val (batteryPercent, batteryCharging, batteryTemp) = readBatteryInfo()
        val (networkLabel, networkConnected) = readNetworkInfo()
        val runtime = Runtime.getRuntime()
        val jvmUsed = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val jvmMax = runtime.maxMemory().coerceAtLeast(1L)
        val cacheBytes = directorySize(context.cacheDir)
        val dm = context.resources.displayMetrics
        val screenStr = "${dm.widthPixels} × ${dm.heightPixels} px (${dm.densityDpi} dpi)"

        val ramUsageFraction = if (ramTotal != null && ramAvail != null && ramTotal > 0L) {
            ((ramTotal - ramAvail).toFloat() / ramTotal.toFloat()).coerceIn(0f, 1f)
        } else {
            (jvmUsed.toFloat() / jvmMax.toFloat()).coerceIn(0f, 1f)
        }
        val nextHistory = (previousHistory + ramUsageFraction).takeLast(24)

        return DeviceTelemetry(
            conceptualRamTotalGb = 8.0,
            conceptualStorageTotalGb = 250.0,
            realRamTotalBytes = ramTotal,
            realRamAvailableBytes = ramAvail,
            realStorageTotalBytes = storageTotal,
            realStorageAvailableBytes = storageAvail,
            realBatteryPercent = batteryPercent,
            realBatteryCharging = batteryCharging,
            realBatteryTempC = batteryTemp,
            realCpuCores = runtime.availableProcessors().coerceAtLeast(1),
            realAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "Desconhecido" },
            realAndroidVersion = Build.VERSION.RELEASE.orEmpty().ifBlank { "Desconhecido" },
            realApiLevel = Build.VERSION.SDK_INT,
            realManufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            realModel = Build.MODEL.orEmpty().ifBlank { "Desconhecido" },
            realSecurityPatch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Build.VERSION.SECURITY_PATCH.ifBlank { "Indisponível" }
            } else {
                "Indisponível"
            },
            realNetworkLabel = networkLabel,
            realNetworkConnected = networkConnected,
            realJvmUsedBytes = jvmUsed,
            realJvmMaxBytes = jvmMax,
            realCacheBytes = cacheBytes,
            realScreenMetrics = screenStr,
            updatedAtLabel = timeFormat.format(Date()),
            ramHistory = nextHistory,
        )
    }

    fun clearAppCache(): Long {
        val before = directorySize(context.cacheDir)
        context.cacheDir?.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
        val after = directorySize(context.cacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    private fun readMemoryInfo(): Pair<Long?, Long?> = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return@runCatching Pair(null, null)
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val total = info.totalMem.takeIf { it > 0L }
        val avail = info.availMem.takeIf { it >= 0L }
        Pair(total, avail)
    }.getOrDefault(Pair(null, null))

    private fun readStorageInfo(): Pair<Long?, Long?> = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes.takeIf { it > 0L }
        val avail = stat.availableBytes.takeIf { it >= 0L }
        Pair(total, avail)
    }.getOrDefault(Pair(null, null))

    private data class BatteryReading(
        val percent: Int?,
        val charging: Boolean?,
        val tempC: Float?,
    )

    private fun readBatteryInfo(): BatteryReading = runCatching {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return@runCatching BatteryReading(null, null, null)
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else null
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = if (status == -1) {
            null
        } else {
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        }
        val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        val tempC = if (rawTemp != Int.MIN_VALUE && rawTemp > 0) rawTemp / 10f else null
        BatteryReading(pct, isCharging, tempC)
    }.getOrDefault(BatteryReading(null, null, null))

    private fun readNetworkInfo(): Pair<String, Boolean> = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching Pair("Indisponível", false)
        val active = cm.activeNetwork ?: return@runCatching Pair("Offline", false)
        val caps = cm.getNetworkCapabilities(active) ?: return@runCatching Pair("Offline", false)
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val label = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Dados Móveis"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            hasInternet -> "Conectado"
            else -> "Sem Internet"
        }
        Pair(label, hasInternet)
    }.getOrDefault(Pair("Indisponível", false))

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { directorySize(it) } ?: 0L
    }

    companion object {
        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return String.format(Locale("pt", "BR"), "%.1f KB", kb)
            val mb = kb / 1024.0
            if (mb < 1024.0) return String.format(Locale("pt", "BR"), "%.1f MB", mb)
            val gb = mb / 1024.0
            return String.format(Locale("pt", "BR"), "%.2f GB", gb)
        }
    }
}
