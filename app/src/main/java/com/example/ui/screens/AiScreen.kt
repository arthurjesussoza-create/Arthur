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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AiUiState
import com.example.model.ChatMessage
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar
import com.example.ui.theme.LocalRatColors

@Composable
fun AiScreen(
    isLiveAiEnabled: Boolean,
    messages: List<ChatMessage>,
    aiState: AiUiState,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToOs)
    val primary = MaterialTheme.colorScheme.primary
    val ratColors = LocalRatColors.current
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var draft by remember { mutableStateOf("") }

    val previewOrb = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_rat_ai_core_1798344056914)
    } else null

    val quickPrompts = remember {
        listOf(
            "Como está a RAM do aparelho?",
            "Como consultar o clima real?",
            "O que posso fazer no RAT Files?",
            "Resumir o perfil do RAT OS",
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    fun sendCurrent() {
        val text = draft.trim()
        if (text.isNotEmpty()) {
            onSendMessage(text)
            draft = ""
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT AI",
            subtitle = if (isLiveAiEnabled) "ASSISTENTE GEMINI CONECTADO" else "MODO DEMONSTRAÇÃO LOCAL",
            onBack = onBackToOs,
            trailing = {
                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("ai_clear_button"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Limpar conversa", tint = primary)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(bottom = 86.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Mandatory honest notice banner since Firebase was declined
            if (!isLiveAiEnabled) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ratColors.warning.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, ratColors.warning.copy(alpha = 0.48f)),
                    modifier = Modifier.fillMaxWidth().testTag("ai_firebase_notice_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = ratColors.warning, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Recursos de IA ao vivo (Gemini) requerem Firebase ativado. As respostas abaixo são exemplos locais pré-definidos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Neural Core Header Card
            HoloCard(cornerRadius = 18.dp, backgroundAlpha = 0.68f) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = R.drawable.img_rat_ai_core_1798344056914,
                        contentDescription = "Núcleo RAT AI",
                        placeholder = previewOrb,
                        error = previewOrb,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Núcleo Neural RAT AI", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            text = if (isLiveAiEnabled) "Pronto para perguntas." else "Respondendo com exemplos locais + leituras reais do aparelho.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubble(
                        message = msg,
                        onCopy = { clipboard.setText(AnnotatedString(msg.text)) },
                    )
                }
                if (aiState is AiUiState.Thinking) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = primary)
                            Text("Processando resposta…", style = MaterialTheme.typography.labelSmall, color = primary)
                        }
                    }
                }
            }

            // Quick Prompt Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(quickPrompts) { prompt ->
                    AssistChip(
                        onClick = { onSendMessage(prompt) },
                        label = { Text(prompt, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            // Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Pergunte ao RAT AI…") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.9f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                        focusedBorderColor = primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendCurrent() }),
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
                )
                Surface(
                    onClick = { sendCurrent() },
                    shape = CircleShape,
                    color = primary,
                    modifier = Modifier.size(48.dp).testTag("ai_send_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Enviar mensagem",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    onCopy: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val align = if (message.isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp,
            ),
            color = if (message.isUser) primary.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.84f),
            border = BorderStroke(
                width = 1.dp,
                color = if (message.isUser) primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(0.88f),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (message.isSampleNotice) "Exemplo local · ${message.timestampLabel}" else message.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!message.isUser) {
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copiar resposta",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
