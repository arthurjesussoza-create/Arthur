package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.model.ApkPackageInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream

class ApkInstallerRepository(private val context: Context) {

    private val stagingDir: File
        get() = File(context.cacheDir, "apk_install").apply { if (!exists()) mkdirs() }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun buildUnknownSourcesSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    suspend fun stageAndInspectApk(uri: Uri): Result<ApkPackageInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val displayName = resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "pacote_${System.currentTimeMillis()}.apk"

            val safeName = displayName
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .let { if (it.lowercase().endsWith(".apk")) it else "$it.apk" }

            // Clean older staged APKs so cache stays lean
            clearStagedApks()
            val stagedFile = File(stagingDir, safeName)

            resolver.openInputStream(uri)?.use { input ->
                stagedFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Não foi possível ler o arquivo selecionado.")

            if (!stagedFile.exists() || stagedFile.length() < 4L) {
                stagedFile.delete()
                error("O arquivo selecionado está vazio ou corrompido.")
            }

            // Validate ZIP/APK magic bytes ("PK\u0003\u0004") before handing to PackageManager
            val header = ByteArray(4)
            FileInputStream(stagedFile).use { it.read(header) }
            val isZip = header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
            if (!isZip) {
                stagedFile.delete()
                error("O arquivo selecionado não é um pacote APK válido.")
            }

            val pm = context.packageManager
            val archiveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(
                    stagedFile.absolutePath,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(stagedFile.absolutePath, PackageManager.GET_PERMISSIONS)
            } ?: run {
                stagedFile.delete()
                error("Não foi possível ler os metadados deste APK. O arquivo pode estar corrompido ou incompatível.")
            }

            val appInfo = archiveInfo.applicationInfo?.apply {
                sourceDir = stagedFile.absolutePath
                publicSourceDir = stagedFile.absolutePath
            }

            val appLabel = appInfo?.let {
                runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
            }?.takeIf { it.isNotBlank() } ?: safeName.removeSuffix(".apk")

            val iconDrawable = appInfo?.let {
                runCatching { pm.getApplicationIcon(it) }.getOrNull()
            }

            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                archiveInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archiveInfo.versionCode.toLong()
            }

            val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                appInfo?.minSdkVersion
            } else null

            val permissions = archiveInfo.requestedPermissions?.toList().orEmpty()
            val installedVersion = readInstalledVersion(archiveInfo.packageName)

            ApkPackageInfo(
                fileName = displayName,
                stagedFilePath = stagedFile.absolutePath,
                fileSizeBytes = stagedFile.length(),
                appName = appLabel,
                packageName = archiveInfo.packageName,
                versionName = archiveInfo.versionName ?: "—",
                versionCode = versionCode,
                minSdk = minSdk,
                targetSdk = appInfo?.targetSdkVersion,
                requestedPermissions = permissions,
                iconDrawable = iconDrawable,
                alreadyInstalledVersion = installedVersion,
            )
        }
    }

    fun buildInstallIntent(stagedFilePath: String): Result<Intent> = runCatching {
        val file = File(stagedFilePath)
        val rootCanonical = stagingDir.canonicalFile
        val targetCanonical = file.canonicalFile
        require(targetCanonical.path.startsWith(rootCanonical.path) && targetCanonical.exists()) {
            "Arquivo APK não encontrado na área segura."
        }
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            targetCanonical,
        )
        Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_RETURN_RESULT, true)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, false)
        }
    }

    fun readInstalledVersion(packageName: String): String? = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                packageName,
                PackageManager.PackageInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, 0)
        }
        info.versionName ?: "Instalado"
    }.getOrNull()

    fun getStagedCacheBytes(): Long {
        return stagingDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun clearStagedApks(): Long {
        val before = getStagedCacheBytes()
        stagingDir.listFiles()?.forEach { file ->
            runCatching { file.deleteRecursively() }
        }
        return (before - getStagedCacheBytes()).coerceAtLeast(0L)
    }
}
