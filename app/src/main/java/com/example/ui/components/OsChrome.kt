package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DeviceTelemetry
import com.example.model.NotificationCategory
import com.example.model.OsNotification
import com.example.model.OsPreferences
import com.example.model.OsScreen
import com.example.ui.theme.LocalRatColors

@Composable
fun OsTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("app_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Voltar ao início",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

@Composable
fun OsFloatingDock(
    currentScreen: OsScreen,
    onNavigate: (OsScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        Triple(OsScreen.HOME, Icons.Rounded.Home, "Início"),
        Triple(OsScreen.BROWSER, Icons.Rounded.Public, "Browser"),
        Triple(OsScreen.FILES, Icons.Rounded.Folder, "Files"),
        Triple(OsScreen.MUSIC, Icons.Rounded.MusicNote, "Music"),
        Triple(OsScreen.INSTALLER, Icons.Rounded.InstallMobile, "Installer"),
        Triple(OsScreen.AI, Icons.Rounded.AutoAwesome, "RAT AI"),
        Triple(OsScreen.SETTINGS, Icons.Rounded.Settings, "Ajustes"),
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        HoloCard(
            cornerRadius = 28.dp,
            backgroundAlpha = 0.84f,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { (screen, icon, desc) ->
                    val selected = screen == currentScreen
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                } else {
                                    Color.Transparent
                                }
                            )
                            .clickable { onNavigate(screen) }
                            .testTag("dock_${screen.routeId}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = icon,
                                contentDescription = desc,
                                tint = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp),
                            )
                            if (selected) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(
                                    modifier = Modifier
                                        .size(width = 14.dp, height = 2.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OsNavRail(
    currentScreen: OsScreen,
    notificationCount: Int,
    onNavigate: (OsScreen) -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val navItems = listOf(
        Triple(OsScreen.HOME, Icons.Rounded.Home, "Início"),
        Triple(OsScreen.DEVICE, Icons.Rounded.Memory, "Dispositivo"),
        Triple(OsScreen.BROWSER, Icons.Rounded.Public, "Browser"),
        Triple(OsScreen.FILES, Icons.Rounded.Folder, "Files"),
        Triple(OsScreen.MUSIC, Icons.Rounded.MusicNote, "Music"),
        Triple(OsScreen.INSTALLER, Icons.Rounded.InstallMobile, "Installer"),
        Triple(OsScreen.AI, Icons.Rounded.AutoAwesome, "RAT AI"),
        Triple(OsScreen.SETTINGS, Icons.Rounded.Settings, "Ajustes"),
    )

    Surface(
        modifier = modifier.fillMaxHeight().width(80.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .clickable { onOpenNotifications() }
                    .testTag("rail_notifications_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = "Notificações ($notificationCount)",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            navItems.forEach { (screen, icon, label) ->
                val selected = currentScreen == screen
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                            } else Color.Transparent
                        )
                        .clickable { onNavigate(screen) }
                        .testTag("rail_${screen.routeId}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun NotificationShadeOverlay(
    visible: Boolean,
    notifications: List<OsNotification>,
    telemetry: DeviceTelemetry,
    preferences: OsPreferences,
    onDismissShade: () -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenScreen: (OsScreen) -> Unit,
    onToggleHolo: () -> Unit,
    onToggleFocus: () -> Unit,
    onToggleCompactGrid: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.82f))
                .clickable(onClick = onDismissShade)
                .testTag("notification_shade_overlay"),
            contentAlignment = Alignment.TopCenter,
        ) {
            HoloCard(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .clickable(enabled = false) {},
                cornerRadius = 26.dp,
                backgroundAlpha = 0.94f,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CENTRAL DO SISTEMA",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Notificações e Controles",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = onDismissShade,
                            modifier = Modifier.testTag("close_notifications_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Fechar painel",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Live Hardware Chips Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickToggleChip(
                            icon = if (telemetry.realNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            label = telemetry.realNetworkLabel,
                            active = telemetry.realNetworkConnected,
                            onClick = { onOpenScreen(OsScreen.DEVICE) },
                            modifier = Modifier.weight(1f).testTag("shade_net_chip"),
                        )
                        QuickToggleChip(
                            icon = if (telemetry.realBatteryCharging == true) {
                                Icons.Rounded.BatteryChargingFull
                            } else Icons.Rounded.BatteryStd,
                            label = telemetry.realBatteryPercent?.let { "$it%" } ?: "N/D",
                            active = (telemetry.realBatteryPercent ?: 0) > 20,
                            onClick = { onOpenScreen(OsScreen.DEVICE) },
                            modifier = Modifier.weight(1f).testTag("shade_battery_chip"),
                        )
                    }

                    // Functional OS Quick Toggles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickToggleChip(
                            icon = Icons.Rounded.Layers,
                            label = "Holo",
                            active = preferences.holoEffectsEnabled,
                            onClick = onToggleHolo,
                            modifier = Modifier.weight(1f).testTag("shade_holo_toggle"),
                        )
                        QuickToggleChip(
                            icon = Icons.Rounded.DoNotDisturbOn,
                            label = "Foco",
                            active = preferences.focusMode,
                            onClick = onToggleFocus,
                            modifier = Modifier.weight(1f).testTag("shade_focus_toggle"),
                        )
                        QuickToggleChip(
                            icon = Icons.Rounded.GridView,
                            label = "Grade+",
                            active = preferences.compactGrid,
                            onClick = onToggleCompactGrid,
                            modifier = Modifier.weight(1f).testTag("shade_grid_toggle"),
                        )
                        QuickToggleChip(
                            icon = Icons.Rounded.Settings,
                            label = "Ajustes",
                            active = false,
                            onClick = { onOpenScreen(OsScreen.SETTINGS) },
                            modifier = Modifier.weight(1f).testTag("shade_settings_button"),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${notifications.size} evento(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (notifications.isNotEmpty()) {
                            TextButton(
                                onClick = onClearAll,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("clear_notifications_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Limpar tudo", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (notifications.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Nenhuma notificação ativa.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth().height(240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(notifications, key = { it.id }) { item ->
                                NotificationRow(
                                    notification = item,
                                    onTap = {
                                        item.actionScreen?.let { onOpenScreen(it) }
                                    },
                                    onDismiss = { onDismissNotification(item.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (active) primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
        border = BorderStroke(
            width = 1.dp,
            color = if (active) primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NotificationRow(
    notification: OsNotification,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
) {
    val ratColors = LocalRatColors.current
    val (icon, tint) = when (notification.category) {
        NotificationCategory.SYSTEM -> Icons.Rounded.Memory to MaterialTheme.colorScheme.primary
        NotificationCategory.WEATHER -> Icons.Rounded.WbCloudy to MaterialTheme.colorScheme.tertiary
        NotificationCategory.MEDIA -> Icons.Rounded.MusicNote to MaterialTheme.colorScheme.secondary
        NotificationCategory.FILES -> Icons.Rounded.Folder to ratColors.online
        NotificationCategory.SECURITY -> Icons.Rounded.Security to ratColors.warning
    }

    Surface(
        onClick = onTap,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notification.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = notification.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = notification.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (notification.dismissible) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dispensar notificação",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
