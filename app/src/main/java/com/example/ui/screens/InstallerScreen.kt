package com.example.ui.screens

import android.app.Activity
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DeviceTelemetryProvider
import com.example.model.ApkInstallStatus
import com.example.model.ApkPackageInfo
import com.example.model.InstallerHistoryItem
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar
import com.example.ui.theme.LocalRatColors

@Composable
fun InstallerScreen(
    status: ApkInstallStatus,
    canInstallUnknownApps: Boolean,
    stagedCacheBytes: Long,
    history: List<InstallerHistoryItem>,
    onSelectApkUri: (Uri) -> Unit,
    onRefreshPermission: () -> Unit,
    onRequestUnknownSourcesIntent: () -> android.content.Intent,
    onBuildInstallIntent: (String) -> Result<android.content.Intent>,
    onInstallStarted: (ApkPackageInfo) -> Unit,
    onInstallResult: (resultCode: Int) -> Unit,
    onVerifyPackage: (ApkPackageInfo) -> Unit,
    onClearStagedCache: () -> Unit,
    onResetStatus: () -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToOs)
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    var localError by remember { mutableStateOf<String?>(null) }

    // Re-check unknown-sources permission & installation state whenever user returns from Settings / Installer
    DisposableEffect(lifecycleOwner, status) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermission()
                if (status is ApkInstallStatus.Installing) {
                    onVerifyPackage(status.info)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Zero-permission SAF picker for APK files
    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        localError = null
        uri?.let(onSelectApkUri)
    }

    val permissionSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshPermission()
    }

    val installerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        onInstallResult(result.resultCode)
    }

    fun triggerOfficialInstall(info: ApkPackageInfo) {
        localError = null
        if (!canInstallUnknownApps) {
            permissionSettingsLauncher.launch(onRequestUnknownSourcesIntent())
            return
        }
        onBuildInstallIntent(info.stagedFilePath)
            .onSuccess { intent ->
                onInstallStarted(info)
                runCatching {
                    installerLauncher.launch(intent)
                }.onFailure { err ->
                    // Fallback: try launching directly if ActivityResult launch is rejected
                    val fallback = runCatching {
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        true
                    }.getOrDefault(false)
                    if (!fallback) {
                        localError = "Não foi possível abrir o instalador oficial do Android (${err.javaClass.simpleName})."
                        onInstallResult(Activity.RESULT_CANCELED)
                    }
                }
            }
            .onFailure { err ->
                localError = err.localizedMessage ?: "Falha ao preparar o arquivo APK."
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT Installer",
            subtitle = "INSTALADOR OFICIAL DO ANDROID (CONFIRMAÇÃO EXPLÍCITA)",
            onBack = onBackToOs,
            trailing = {
                if (stagedCacheBytes > 0L) {
                    IconButton(
                        onClick = onClearStagedCache,
                        modifier = Modifier.testTag("installer_clear_cache_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = "Limpar APKs temporários",
                            tint = primary,
                        )
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Security Guarantee Notice
            item {
                HoloCard(
                    cornerRadius = 18.dp,
                    accentColor = ratColors.online,
                    backgroundAlpha = 0.72f,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = ratColors.online,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Todas as instalações usam exclusivamente o instalador oficial do Android e exigem sua confirmação manual. Nenhuma instalação é feita em segundo plano.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Unknown Sources Permission Status Card
            item {
                HoloCard(
                    cornerRadius = 18.dp,
                    accentColor = if (canInstallUnknownApps) ratColors.online else ratColors.warning,
                    backgroundAlpha = 0.74f,
                    modifier = Modifier.testTag("installer_permission_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (canInstallUnknownApps) Icons.Rounded.VerifiedUser else Icons.Rounded.Settings,
                            contentDescription = null,
                            tint = if (canInstallUnknownApps) ratColors.online else ratColors.warning,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (canInstallUnknownApps) {
                                    "Permissão de instalação ativa"
                                } else {
                                    "Permissão pendente no Android"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (canInstallUnknownApps) {
                                    "O RAT Android OS está autorizado a abrir o instalador do sistema."
                                } else {
                                    "Ative \"Instalar apps desconhecidos\" nas configurações do Android para prosseguir."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (!canInstallUnknownApps) {
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { permissionSettingsLauncher.launch(onRequestUnknownSourcesIntent()) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ratColors.warning.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("installer_open_permission_button"),
                            ) {
                                Text("Ativar", style = MaterialTheme.typography.labelSmall, color = ratColors.warning)
                            }
                        }
                    }
                }
            }

            // Pick APK Hero CTA Card
            item {
                HoloCard(
                    cornerRadius = 22.dp,
                    backgroundAlpha = 0.8f,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                        Text(
                            text = "Selecionar Pacote APK",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Escolha um arquivo .apk usando o seletor seguro do Android (sem permissões amplas de armazenamento).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = {
                                apkPicker.launch(
                                    arrayOf(
                                        "application/vnd.android.package-archive",
                                        "application/octet-stream",
                                    )
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("installer_pick_apk_button"),
                        ) {
                            Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Escolher arquivo APK", style = MaterialTheme.typography.labelLarge)
                        }
                        if (stagedCacheBytes > 0L) {
                            Text(
                                text = "Cache temporário de APK: ${DeviceTelemetryProvider.formatBytes(stagedCacheBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Local launch error if any
            localError?.let { msg ->
                item {
                    StatusResultBanner(
                        icon = Icons.Rounded.ErrorOutline,
                        tint = MaterialTheme.colorScheme.error,
                        title = "Falha ao abrir instalador",
                        message = msg,
                        onDismiss = { localError = null },
                    )
                }
            }

            // Current Status / Inspected Package Info
            item {
                when (status) {
                    is ApkInstallStatus.Idle -> Unit

                    is ApkInstallStatus.Inspecting -> {
                        HoloCard(cornerRadius = 18.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = primary)
                                Text("Validando assinatura estrutural e metadados do APK…", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    is ApkInstallStatus.Ready -> {
                        ApkDetailsCard(
                            info = status.info,
                            canInstallUnknownApps = canInstallUnknownApps,
                            isInstalling = false,
                            onInstallClick = { triggerOfficialInstall(status.info) },
                            onVerifyClick = { onVerifyPackage(status.info) },
                        )
                    }

                    is ApkInstallStatus.PermissionRequired -> {
                        ApkDetailsCard(
                            info = status.info,
                            canInstallUnknownApps = false,
                            isInstalling = false,
                            onInstallClick = { triggerOfficialInstall(status.info) },
                            onVerifyClick = { onVerifyPackage(status.info) },
                        )
                    }

                    is ApkInstallStatus.Installing -> {
                        ApkDetailsCard(
                            info = status.info,
                            canInstallUnknownApps = canInstallUnknownApps,
                            isInstalling = true,
                            onInstallClick = { triggerOfficialInstall(status.info) },
                            onVerifyClick = { onVerifyPackage(status.info) },
                        )
                    }

                    is ApkInstallStatus.Success -> {
                        StatusResultBanner(
                            icon = Icons.Rounded.CheckCircle,
                            tint = ratColors.online,
                            title = "Instalação concluída",
                            message = status.message,
                            onDismiss = onResetStatus,
                        )
                    }

                    is ApkInstallStatus.Cancelled -> {
                        StatusResultBanner(
                            icon = Icons.Rounded.Cancel,
                            tint = ratColors.warning,
                            title = "Instalação cancelada",
                            message = status.message,
                            onDismiss = onResetStatus,
                        )
                    }

                    is ApkInstallStatus.Error -> {
                        StatusResultBanner(
                            icon = Icons.Rounded.ErrorOutline,
                            tint = MaterialTheme.colorScheme.error,
                            title = "Erro no pacote APK",
                            message = status.message,
                            onDismiss = onResetStatus,
                        )
                    }
                }
            }

            // Session History
            if (history.isNotEmpty()) {
                item {
                    Text(
                        text = "REGISTRO DESTA SESSÃO (${history.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                    )
                }
                items(history, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (item.isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Android,
                                contentDescription = null,
                                tint = if (item.isSuccess) ratColors.online else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.appName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${item.packageName} · v${item.versionLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    item.outcomeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isSuccess) ratColors.online else ratColors.warning,
                                )
                                Text(item.timestampLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApkDetailsCard(
    info: ApkPackageInfo,
    canInstallUnknownApps: Boolean,
    isInstalling: Boolean,
    onInstallClick: () -> Unit,
    onVerifyClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current
    var showPermissions by remember(info.packageName) { mutableStateOf(false) }
    val iconBitmap = remember(info.stagedFilePath) {
        runCatching { info.iconDrawable?.toBitmap(width = 128, height = 128)?.asImageBitmap() }.getOrNull()
    }

    HoloCard(
        cornerRadius = 22.dp,
        backgroundAlpha = 0.85f,
        modifier = Modifier.fillMaxWidth().testTag("installer_apk_details_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (iconBitmap != null) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = "Ícone de ${info.appName}",
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)),
                        )
                    } else {
                        Icon(Icons.Rounded.Android, contentDescription = null, tint = primary, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = info.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = info.packageName,
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            ApkMetaRow("Arquivo", info.fileName)
            ApkMetaRow("Versão", "${info.versionName} (cód. ${info.versionCode})")
            ApkMetaRow("Tamanho", DeviceTelemetryProvider.formatBytes(info.fileSizeBytes))
            ApkMetaRow("SDK Mínimo / Alvo", "API ${info.minSdk ?: "?"} / API ${info.targetSdk ?: "?"}")
            if (info.alreadyInstalledVersion != null) {
                ApkMetaRow("Já instalado", "Sim (v${info.alreadyInstalledVersion})")
            } else {
                ApkMetaRow("Status no aparelho", "Não instalado")
            }

            // Expandable permissions list so user can review before installing
            if (info.requestedPermissions.isNotEmpty()) {
                Surface(
                    onClick = { showPermissions = !showPermissions },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Permissões declaradas (${info.requestedPermissions.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = if (showPermissions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Expandir permissões",
                            tint = primary,
                        )
                    }
                }
                AnimatedVisibility(visible = showPermissions) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.8f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        info.requestedPermissions.forEach { perm ->
                            Text(
                                text = "• ${perm.removePrefix("android.permission.")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onInstallClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canInstallUnknownApps) primary else ratColors.warning,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.weight(1f).testTag("installer_launch_official_button"),
                ) {
                    Icon(
                        imageVector = if (canInstallUnknownApps) Icons.Rounded.InstallMobile else Icons.Rounded.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canInstallUnknownApps) {
                            if (isInstalling) "Abrir instalador novamente" else "Instalar com Android"
                        } else {
                            "Permitir instalação"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onVerifyClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("installer_verify_button"),
                ) {
                    Text("Verificar", style = MaterialTheme.typography.labelMedium, color = primary)
                }
            }
        }
    }
}

@Composable
private fun ApkMetaRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusResultBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    title: String,
    message: String,
    onDismiss: () -> Unit,
) {
    HoloCard(cornerRadius = 18.dp, accentColor = tint, backgroundAlpha = 0.8f) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = tint)
                Text(message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            }
            TextButton(onClick = onDismiss) {
                Text("OK", color = tint)
            }
        }
    }
}
