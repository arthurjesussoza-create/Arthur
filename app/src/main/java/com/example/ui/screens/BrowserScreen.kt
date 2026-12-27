package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.BrowserBookmark
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    pendingUrl: String?,
    bookmarks: List<BrowserBookmark>,
    history: List<String>,
    onConsumePendingUrl: () -> Unit,
    normalizeUrl: (String) -> String,
    onAddBookmark: (String, String) -> Unit,
    onRemoveBookmark: (String) -> Unit,
    onRecordHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary

    var showingHomePage by remember { mutableStateOf(pendingUrl.isNullOrBlank()) }
    var addressText by remember { mutableStateOf(pendingUrl.orEmpty()) }
    var currentUrl by remember { mutableStateOf("") }
    var pageTitle by remember { mutableStateOf("Nova Aba") }
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showErrorText by remember { mutableStateOf<String?>(null) }

    val webView = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.setSupportZoom(true)
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    isLoading = true
                    showErrorText = null
                    url?.let {
                        currentUrl = it
                        addressText = it
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    isLoading = false
                    loadProgress = 100
                    pageTitle = view?.title?.takeIf { it.isNotBlank() } ?: "Página Web"
                    url?.let {
                        currentUrl = it
                        addressText = it
                        if (it.startsWith("https://") || it.startsWith("http://")) {
                            onRecordHistory(it)
                        }
                    }
                    canGoBack = view?.canGoBack() == true
                    canGoForward = view?.canGoForward() == true
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: android.webkit.WebResourceRequest?,
                    error: android.webkit.WebResourceError?,
                ) {
                    if (request?.isForMainFrame == true) {
                        isLoading = false
                        showErrorText = "Não foi possível carregar esta página. Verifique sua conexão."
                    }
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { webView.destroy() }
    }

    fun navigateTo(raw: String) {
        val target = normalizeUrl(raw)
        showingHomePage = false
        showErrorText = null
        addressText = target
        currentUrl = target
        webView.loadUrl(target)
    }

    LaunchedEffect(pendingUrl) {
        if (!pendingUrl.isNullOrBlank()) {
            navigateTo(pendingUrl)
            onConsumePendingUrl()
        }
    }

    BackHandler {
        if (!showingHomePage && webView.canGoBack()) {
            webView.goBack()
        } else if (!showingHomePage) {
            showingHomePage = true
            addressText = ""
            showErrorText = null
        } else {
            onBackToOs()
        }
    }

    val isBookmarked = bookmarks.any { it.url == currentUrl }

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT Browser",
            subtitle = if (showingHomePage) "PÁGINA INICIAL DEMONSTRATIVA" else pageTitle,
            onBack = onBackToOs,
            trailing = {
                IconButton(
                    onClick = { showHistoryDialog = true },
                    modifier = Modifier.testTag("browser_history_button"),
                ) {
                    Icon(Icons.Rounded.History, contentDescription = "Histórico", tint = primary)
                }
            }
        )

        // Address Bar + Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OutlinedTextField(
                value = addressText,
                onValueChange = { addressText = it },
                placeholder = { Text("Digite URL ou pesquisa…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = {
                    Icon(
                        imageVector = if (!showingHomePage && currentUrl.startsWith("https://")) Icons.Rounded.Lock else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = primary,
                        modifier = Modifier.size(18.dp),
                    )
                },
                trailingIcon = {
                    if (!showingHomePage && currentUrl.isNotBlank()) {
                        IconButton(
                            onClick = {
                                if (isBookmarked) {
                                    bookmarks.firstOrNull { it.url == currentUrl }?.let { onRemoveBookmark(it.id) }
                                } else {
                                    onAddBookmark(pageTitle, currentUrl)
                                }
                            },
                            modifier = Modifier.testTag("browser_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "Favoritar",
                                tint = primary,
                            )
                        }
                    } else if (addressText.isNotBlank()) {
                        IconButton(onClick = { addressText = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Limpar URL")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.7f),
                    focusedBorderColor = primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { navigateTo(addressText) }),
                modifier = Modifier.weight(1f).testTag("browser_address_input"),
            )
        }

        // Toolbar row
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    if (!showingHomePage && webView.canGoBack()) webView.goBack()
                    else showingHomePage = true
                },
                enabled = !showingHomePage,
                modifier = Modifier.testTag("browser_nav_back"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar página")
            }
            IconButton(
                onClick = { if (webView.canGoForward()) webView.goForward() },
                enabled = !showingHomePage && canGoForward,
                modifier = Modifier.testTag("browser_nav_forward"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Avançar página")
            }
            IconButton(
                onClick = {
                    if (isLoading) webView.stopLoading()
                    else if (!showingHomePage) webView.reload()
                },
                enabled = !showingHomePage,
                modifier = Modifier.testTag("browser_nav_reload"),
            ) {
                Icon(
                    imageVector = if (isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    contentDescription = if (isLoading) "Parar" else "Recarregar",
                )
            }
            IconButton(
                onClick = {
                    showingHomePage = true
                    addressText = ""
                    showErrorText = null
                },
                modifier = Modifier.testTag("browser_nav_home"),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = "Página inicial RAT Browser", tint = if (showingHomePage) primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        if (isLoading && loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = primary,
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        // Main Area: either RAT Start Page OR real WebView
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(bottom = 86.dp),
        ) {
            if (showingHomePage) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        HoloCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("RAT BROWSER · HUB SEGURO", style = MaterialTheme.typography.labelMedium, color = primary)
                                Text("Navegação demonstrativa com WebView real", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                Text(
                                    "Toque em um favorito abaixo ou digite qualquer endereço HTTPS/pesquisa na barra superior.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    item {
                        Text("FAVORITOS SALVOS", style = MaterialTheme.typography.labelMedium, color = primary)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxWidth().height(176.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(bookmarks, key = { it.id }) { bm ->
                                HoloCard(
                                    cornerRadius = 16.dp,
                                    onClick = { navigateTo(bm.url) },
                                    modifier = Modifier.testTag("bookmark_${bm.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Rounded.Public, contentDescription = null, tint = primary, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bm.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(bm.url.removePrefix("https://"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (history.isNotEmpty()) {
                        item {
                            Text("RECENTES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        items(history.take(5)) { url ->
                            Surface(
                                onClick = { navigateTo(url) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Rounded.History, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(url, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            } else {
                AndroidView(
                    factory = { webView },
                    modifier = Modifier.fillMaxSize().testTag("browser_webview"),
                )
                if (showErrorText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.92f))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        HoloCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, tint = primary, modifier = Modifier.size(36.dp))
                                Text(showErrorText.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                TextButton(onClick = { webView.reload() }) { Text("Tentar novamente") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Histórico do Navegador") },
            text = {
                if (history.isEmpty()) {
                    Text("Nenhuma página visitada ainda.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().height(240.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(history) { url ->
                            Text(
                                text = url,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showHistoryDialog = false
                                        navigateTo(url)
                                    }
                                    .padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (history.isNotEmpty()) {
                    TextButton(onClick = {
                        onClearHistory()
                        showHistoryDialog = false
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Limpar")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Fechar") }
            },
        )
    }
}
