package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalcHistoryItem
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar

@Composable
fun CalculatorScreen(
    expression: String,
    preview: String,
    scientific: Boolean,
    hapticEnabled: Boolean,
    history: List<CalcHistoryItem>,
    onAppend: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEquals: () -> Unit,
    onToggleScientific: () -> Unit,
    onSelectHistoryExpression: (String) -> Unit,
    onClearHistory: () -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToOs)
    val primary = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current
    var showHistory by remember { mutableStateOf(false) }

    fun tap(action: () -> Unit) {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        action()
    }

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT Calculator",
            subtitle = if (scientific) "MODO CIENTÍFICO" else "MODO PADRÃO",
            onBack = onBackToOs,
            trailing = {
                Row {
                    IconButton(
                        onClick = { tap(onToggleScientific) },
                        modifier = Modifier.testTag("calc_scientific_toggle"),
                    ) {
                        Icon(
                            Icons.Rounded.Science,
                            contentDescription = "Alternar modo científico",
                            tint = if (scientific) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { showHistory = true },
                        modifier = Modifier.testTag("calc_history_button"),
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = "Histórico", tint = primary)
                    }
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 16.dp)
                .padding(bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Display Card
            HoloCard(
                cornerRadius = 24.dp,
                backgroundAlpha = 0.78f,
                modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.Bottom,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = expression.ifBlank { "0" },
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 34.sp),
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().testTag("calc_expression_text"),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (preview.isNotBlank()) "= $preview" else "",
                        style = MaterialTheme.typography.headlineMedium,
                        color = primary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().testTag("calc_preview_text"),
                    )
                }
            }

            // Scientific Pad
            AnimatedVisibility(visible = scientific) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalcKey("sin", Modifier.weight(1f), isSecondary = true) { tap { onAppend("sin(") } }
                        CalcKey("cos", Modifier.weight(1f), isSecondary = true) { tap { onAppend("cos(") } }
                        CalcKey("tan", Modifier.weight(1f), isSecondary = true) { tap { onAppend("tan(") } }
                        CalcKey("log", Modifier.weight(1f), isSecondary = true) { tap { onAppend("log(") } }
                        CalcKey("ln", Modifier.weight(1f), isSecondary = true) { tap { onAppend("ln(") } }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalcKey("√", Modifier.weight(1f), isSecondary = true) { tap { onAppend("√(") } }
                        CalcKey("x^y", Modifier.weight(1f), isSecondary = true) { tap { onAppend("^") } }
                        CalcKey("(", Modifier.weight(1f), isSecondary = true) { tap { onAppend("(") } }
                        CalcKey(")", Modifier.weight(1f), isSecondary = true) { tap { onAppend(")") } }
                        CalcKey("π", Modifier.weight(1f), isSecondary = true) { tap { onAppend("π") } }
                    }
                }
            }

            // Main Keypad
            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "−"),
                listOf("1", "2", "3", "+"),
                listOf("00", "0", ".", "="),
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { token ->
                        when (token) {
                            "C" -> CalcKey("C", Modifier.weight(1f), isClear = true) { tap(onClear) }
                            "⌫" -> Surface(
                                onClick = { tap(onBackspace) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f).height(60.dp).testTag("calc_key_backspace"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Apagar", tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                            "=" -> CalcKey("=", Modifier.weight(1f), isEquals = true) { tap(onEquals) }
                            "÷", "×", "−", "+", "%" -> CalcKey(token, Modifier.weight(1f), isOperator = true) { tap { onAppend(token) } }
                            else -> CalcKey(token, Modifier.weight(1f)) { tap { onAppend(token) } }
                        }
                    }
                }
            }
        }
    }

    if (showHistory) {
        AlertDialog(
            onDismissRequest = { showHistory = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Histórico de Cálculos") },
            text = {
                if (history.isEmpty()) {
                    Text("Nenhum cálculo salvo ainda.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(history, key = { it.id }) { item ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectHistoryExpression(item.result)
                                        showHistory = false
                                    },
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(item.expression, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("= ${item.result}", style = MaterialTheme.typography.titleMedium, color = primary)
                                        Text(item.timestampLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (history.isNotEmpty()) {
                    TextButton(onClick = { onClearHistory(); showHistory = false }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Limpar")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHistory = false }) { Text("Fechar") }
            },
        )
    }
}

@Composable
private fun CalcKey(
    label: String,
    modifier: Modifier = Modifier,
    isOperator: Boolean = false,
    isEquals: Boolean = false,
    isClear: Boolean = false,
    isSecondary: Boolean = false,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val container = when {
        isEquals -> primary
        isClear -> MaterialTheme.colorScheme.errorContainer
        isOperator -> primary.copy(alpha = 0.2f)
        isSecondary -> MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
    }
    val textColor = when {
        isEquals -> MaterialTheme.colorScheme.onPrimary
        isClear -> MaterialTheme.colorScheme.error
        isOperator -> primary
        else -> MaterialTheme.colorScheme.onBackground
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = container,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOperator || isEquals) primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .height(if (isSecondary) 48.dp else 60.dp)
            .testTag("calc_key_$label"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = if (isSecondary) MaterialTheme.typography.labelLarge else MaterialTheme.typography.headlineMedium,
                fontWeight = if (isEquals || isOperator) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
            )
        }
    }
}
