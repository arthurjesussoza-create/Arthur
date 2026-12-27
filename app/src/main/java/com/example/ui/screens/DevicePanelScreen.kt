package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelemetryProvider
import com.example.model.DeviceTelemetry
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar
import com.example.ui.components.SparklineChart
import com.example.ui.components.TelemetryRing
import com.example.ui.theme.LocalRatColors
import java.util.Locale

@Composable
fun DevicePanelScreen(
    telemetry: DeviceTelemetry,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current

    val realRamUsed = if (telemetry.realRamTotalBytes != null && telemetry.realRamAvailableBytes != null) {
        (telemetry.realRamTotalBytes - telemetry.realRamAvailableBytes).coerceAtLeast(0L)
    } else null
    val realRamFraction = if (realRamUsed != null && telemetry.realRamTotalBytes != null && telemetry.realRamTotalBytes > 0L) {
        (realRamUsed.toFloat() / telemetry.realRamTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val realStorageUsed = if (telemetry.realStorageTotalBytes != null && telemetry.realStorageAvailableBytes != null) {
        (telemetry.realStorageTotalBytes - telemetry.realStorageAvailableBytes).coerceAtLeast(0L)
    } else null
    val realStorageFraction = if (realStorageUsed != null && telemetry.realStorageTotalBytes != null && telemetry.realStorageTotalBytes > 0L) {
        (realStorageUsed.toFloat() / telemetry.realStorageTotalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val jvmFraction = (telemetry.realJvmUsedBytes.toFloat() / telemetry.realJvmMaxBytes.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "Painel do Dispositivo",
            subtitle = "CONCEITUAL × HARDWARE REAL · ${telemetry.updatedAtLabel}",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("device_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Atualizar diagnóstico",
                        tint = primary,
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 900.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // SECTION 1: Conceptual Profile (explicitly marked)
            item {
                HoloCard(
                    cornerRadius = 22.dp,
                    accentColor = ratColors.concept,
                    modifier = Modifier.fillMaxWidth().testTag("device_conceptual_card"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "PERFIL CONCEITUAL RAT OS",
                                style = MaterialTheme.typography.labelMedium,
                                color = ratColors.concept,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ratColors.concept.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, ratColors.concept.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = "REFERÊNCIA VIRTUAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ratColors.concept,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = "Especificação alvo do sistema conceitual (não representa o hardware físico real abaixo).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, ratColors.concept.copy(alpha = 0.28f)),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Icon(Icons.Rounded.Memory, contentDescription = null, tint = ratColors.concept)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("8 GB", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                                    Text("RAM Conceitual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { 1f },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                        color = ratColors.concept,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                                        strokeCap = StrokeCap.Round,
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, ratColors.concept.copy(alpha = 0.28f)),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Icon(Icons.Rounded.Storage, contentDescription = null, tint = ratColors.concept)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text("250 GB", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
                                    Text("Capacidade Conceitual", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { 1f },
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape),
                                        color = ratColors.concept,
                                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                                        strokeCap = StrokeCap.Round,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // SECTION 2: Real Android Hardware Rings
            item {
                HoloCard(
                    cornerRadius = 22.dp,
                    accentColor = ratColors.online,
                    modifier = Modifier.fillMaxWidth().testTag("device_real_rings_card"),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "HARDWARE REAL (ANDROID API)",
                                style = MaterialTheme.typography.labelMedium,
                                color = ratColors.online,
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ratColors.online.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ratColors.online.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = "DADOS REAIS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ratColors.online,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TelemetryRing(
                                    progress = realRamFraction,
                                    size = 110.dp,
                                    color = primary,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (telemetry.realRamTotalBytes != null) "${(realRamFraction * 100).toInt()}%" else "N/D",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text("RAM", style = MaterialTheme.typography.labelSmall, color = primary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = telemetry.realRamTotalBytes?.let { DeviceTelemetryProvider.formatBytes(it) } ?: "Indisponível",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = telemetry.realRamAvailableBytes?.let { "Livre: ${DeviceTelemetryProvider.formatBytes(it)}" } ?: "Sem leitura",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TelemetryRing(
                                    progress = realStorageFraction,
                                    size = 110.dp,
                                    color = MaterialTheme.colorScheme.secondary,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = if (telemetry.realStorageTotalBytes != null) "${(realStorageFraction * 100).toInt()}%" else "N/D",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text("DISCO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = telemetry.realStorageTotalBytes?.let { DeviceTelemetryProvider.formatBytes(it) } ?: "Indisponível",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = telemetry.realStorageAvailableBytes?.let { "Livre: ${DeviceTelemetryProvider.formatBytes(it)}" } ?: "Sem leitura",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // Real-time RAM sparkline chart
                        Text(
                            text = "Histórico de uso de memória (amostragem ao vivo)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SparklineChart(
                            samples = telemetry.ramHistory,
                            modifier = Modifier.fillMaxWidth().height(72.dp),
                            lineColor = primary,
                        )

                        // Quick Cache Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onClearCache,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.weight(1f).testTag("device_clear_cache_button"),
                            ) {
                                Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Limpar cache (${DeviceTelemetryProvider.formatBytes(telemetry.realCacheBytes)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                            OutlinedButton(
                                onClick = onRefresh,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, primary.copy(alpha = 0.5f)),
                                modifier = Modifier.testTag("device_refresh_cta"),
                            ) {
                                Text("Atualizar", style = MaterialTheme.typography.labelMedium, color = primary)
                            }
                        }
                    }
                }
            }

            // Battery & Connectivity Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HoloCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = if (telemetry.realBatteryCharging == true) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                contentDescription = null,
                                tint = primary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = telemetry.realBatteryPercent?.let { "$it%" } ?: "Indisponível",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            val batDetail = buildString {
                                append(
                                    when (telemetry.realBatteryCharging) {
                                        true -> "Carregando"
                                        false -> "Em uso"
                                        null -> "Status indisponível"
                                    }
                                )
                                telemetry.realBatteryTempC?.let {
                                    append(" · ${String.format(Locale("pt", "BR"), "%.1f°C", it)}")
                                }
                            }
                            Text(batDetail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HoloCard(cornerRadius = 18.dp, modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Icon(
                                imageVector = if (telemetry.realNetworkConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                                contentDescription = null,
                                tint = if (telemetry.realNetworkConnected) ratColors.online else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = telemetry.realNetworkLabel,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "Heap JVM: ${(jvmFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Detailed Real Device Specifications
            item {
                HoloCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("ESPECIFICAÇÕES REAIS DO SISTEMA", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        SpecRow("Fabricante", telemetry.realManufacturer)
                        SpecRow("Modelo", telemetry.realModel)
                        SpecRow("Android", "${telemetry.realAndroidVersion} (API ${telemetry.realApiLevel})")
                        SpecRow("Patch de Segurança", telemetry.realSecurityPatch)
                        SpecRow("Núcleos de CPU", "${telemetry.realCpuCores} cores")
                        SpecRow("Arquitetura ABI", telemetry.realAbi)
                        SpecRow("Resolução da Tela", telemetry.realScreenMetrics)
                        SpecRow("Memória Heap do App", "${DeviceTelemetryProvider.formatBytes(telemetry.realJvmUsedBytes)} / ${DeviceTelemetryProvider.formatBytes(telemetry.realJvmMaxBytes)}")
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    }
}
