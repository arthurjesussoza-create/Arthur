package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.DeviceTelemetry
import com.example.model.OsPreferences
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.CyberMint
import com.example.ui.theme.IndigoPulse
import com.example.ui.theme.NeonCyan

@Composable
fun SettingsScreen(
    preferences: OsPreferences,
    telemetry: DeviceTelemetry,
    onAccentChange: (AccentPreset) -> Unit,
    onToggleHolo: (Boolean) -> Unit,
    onToggle24h: (Boolean) -> Unit,
    onToggleSeconds: (Boolean) -> Unit,
    onToggleCelsius: (Boolean) -> Unit,
    onToggleCompactGrid: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleFocus: (Boolean) -> Unit,
    onToggleAutoWeather: (Boolean) -> Unit,
    onClearBrowserHistory: () -> Unit,
    onClearCalcHistory: () -> Unit,
    onClearCache: () -> Unit,
    onResetAll: () -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToOs)
    val primary = MaterialTheme.colorScheme.primary
    var showResetDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT Settings",
            subtitle = "PREFERÊNCIAS SALVAS VIA DATASTORE",
            onBack = onBackToOs,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Theme Preset Selector
            item {
                HoloCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("ESPECTRO HOLOGRÁFICO", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AccentPreset.entries.forEach { preset ->
                                val selected = preferences.accentPreset == preset
                                val dotColor = when (preset) {
                                    AccentPreset.NEON_BLUE -> NeonCyan
                                    AccentPreset.CYBER_CYAN -> CyberMint
                                    AccentPreset.DEEP_INDIGO -> IndigoPulse
                                }
                                Surface(
                                    onClick = { onAccentChange(preset) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) dotColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) dotColor else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier.weight(1f).testTag("settings_accent_${preset.key}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(18.dp).clip(CircleShape).background(dotColor)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interface & Clock
            item {
                HoloCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("RELÓGIO E INTERFACE", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        SettingToggleRow("Efeitos holográficos", "Grade neon e varredura luminosa", preferences.holoEffectsEnabled, onToggleHolo, "toggle_holo")
                        SettingToggleRow("Relógio 24 horas", "Formato HH:mm em vez de AM/PM", preferences.use24HourClock, onToggle24h, "toggle_24h")
                        SettingToggleRow("Mostrar segundos", "Exibe segundos no relógio principal", preferences.showClockSeconds, onToggleSeconds, "toggle_seconds")
                        SettingToggleRow("Grade compacta", "4 colunas de apps no celular", preferences.compactGrid, onToggleCompactGrid, "toggle_compact")
                    }
                }
            }

            // System & Weather
            item {
                HoloCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SISTEMA E CLIMA", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        SettingToggleRow("Temperatura em °C", "Desative para exibir em °F", preferences.useCelsius, onToggleCelsius, "toggle_celsius")
                        SettingToggleRow("Atualizar clima ao abrir", "Consulta Open-Meteo automaticamente", preferences.autoRefreshWeather, onToggleAutoWeather, "toggle_auto_weather")
                        SettingToggleRow("Resposta tátil (Haptic)", "Vibração suave nos botões e calculadora", preferences.hapticFeedback, onToggleHaptic, "toggle_haptic")
                        SettingToggleRow("Modo Foco", "Estado persistente de foco no painel rápido", preferences.focusMode, onToggleFocus, "toggle_focus")
                    }
                }
            }

            // Maintenance Actions
            item {
                HoloCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("MANUTENÇÃO", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onClearBrowserHistory,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("settings_clear_browser"),
                            ) {
                                Text("Limpar Browser", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = onClearCalcHistory,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("settings_clear_calc"),
                            ) {
                                Text("Limpar Calc", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onClearCache,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).testTag("settings_clear_cache"),
                            ) {
                                Text("Limpar Cache", style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedButton(
                                onClick = { showResetDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f).testTag("settings_reset_all"),
                            ) {
                                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Restaurar", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            // About Section (Real device info)
            item {
                HoloCard(cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("SOBRE O RAT ANDROID OS", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        Text("Versão do launcher: 1.0 (Nativo Kotlin + Compose)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        Text("Aparelho real: ${telemetry.realManufacturer} ${telemetry.realModel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Android ${telemetry.realAndroidVersion} (API ${telemetry.realApiLevel}) · ${telemetry.realAbi}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = primary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "RAT AI: Modo demonstração local (requer Firebase AI Logic para Gemini).",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Restaurar preferências?") },
            text = { Text("Isso limpará o tema selecionado, histórico do navegador, histórico da calculadora e cidade salva do clima.") },
            confirmButton = {
                TextButton(onClick = { onResetAll(); showResetDialog = false }) {
                    Text("Restaurar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancelar") }
            },
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.testTag(tag),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    }
}
