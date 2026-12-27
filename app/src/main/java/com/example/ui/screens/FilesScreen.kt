package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoteAdd
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceTelemetryProvider
import com.example.model.DeviceTelemetry
import com.example.model.FileEntry
import com.example.model.FileSortMode
import com.example.ui.components.HoloCard
import com.example.ui.components.OsTopBar
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FilesScreen(
    currentPath: String,
    entries: List<FileEntry>,
    sortMode: FileSortMode,
    gridView: Boolean,
    message: String?,
    telemetry: DeviceTelemetry,
    onClearMessage: () -> Unit,
    onNavigateFolder: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onSetSortMode: (FileSortMode) -> Unit,
    onToggleGridView: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onSaveTextFile: (String, String) -> Unit,
    onReadFileContent: suspend (String) -> Result<String>,
    onGetAbsolutePath: suspend (String) -> String,
    onDeleteEntry: (String, String) -> Unit,
    onRenameEntry: (String, String) -> Unit,
    onDuplicateEntry: (String) -> Unit,
    onImportUri: (Uri) -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val scope = rememberCoroutineScope()
    val dateFormat = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR")) }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var editorTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntry?>(null) }
    var infoTarget by remember { mutableStateOf<Pair<FileEntry, String>?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    // Zero-permission Android document & photo pickers
    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportUri)
    }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onImportUri)
    }

    BackHandler {
        if (currentPath.isNotBlank()) onNavigateUp() else onBackToOs()
    }

    LaunchedEffect(message) {
        if (message != null) {
            kotlinx.coroutines.delay(2500)
            onClearMessage()
        }
    }

    val filtered = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries
        else entries.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT Files",
            subtitle = if (currentPath.isBlank()) "/workspace" else "/workspace/$currentPath",
            onBack = onBackToOs,
            trailing = {
                IconButton(
                    onClick = onToggleGridView,
                    modifier = Modifier.testTag("files_view_toggle"),
                ) {
                    Icon(
                        imageVector = if (gridView) Icons.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = if (gridView) "Modo lista" else "Modo grade",
                        tint = primary,
                    )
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
            // Real Storage Info Header
            HoloCard(cornerRadius = 16.dp, backgroundAlpha = 0.72f) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val realText = if (telemetry.realStorageAvailableBytes != null && telemetry.realStorageTotalBytes != null) {
                            "Real livre: ${DeviceTelemetryProvider.formatBytes(telemetry.realStorageAvailableBytes)} / ${DeviceTelemetryProvider.formatBytes(telemetry.realStorageTotalBytes)}"
                        } else "Armazenamento real indisponível"
                        Text(realText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text("Conceito: 250 GB", style = MaterialTheme.typography.labelSmall, color = primary.copy(alpha = 0.8f))
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { showNewFolderDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("files_new_folder_button"),
                ) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pasta", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                Button(
                    onClick = { editorTarget = Pair("", "") },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("files_new_note_button"),
                ) {
                    Icon(Icons.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nota", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { docPicker.launch(arrayOf("*/*")) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("files_import_doc_button"),
                ) {
                    Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Doc", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).testTag("files_import_photo_button"),
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Foto", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }

            // Search + Sort Chips
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Filtrar nesta pasta…") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("files_search_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (currentPath.isNotBlank()) {
                    IconButton(onClick = onNavigateUp, modifier = Modifier.testTag("files_up_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Subir pasta", tint = primary)
                    }
                }
                FileSortMode.entries.forEach { mode ->
                    FilterChip(
                        selected = sortMode == mode,
                        onClick = { onSetSortMode(mode) },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    )
                }
            }

            if (message != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Pasta vazia", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Crie uma nota, pasta ou importe um arquivo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else if (gridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filtered, key = { it.relativePath }) { entry ->
                        FileEntryCard(
                            entry = entry,
                            compact = true,
                            dateLabel = dateFormat.format(Date(entry.lastModifiedMs)),
                            onOpen = {
                                if (entry.isDirectory) {
                                    onNavigateFolder(entry.relativePath)
                                } else {
                                    scope.launch {
                                        val content = onReadFileContent(entry.relativePath)
                                        content.onSuccess { editorTarget = Pair(entry.name, it) }
                                    }
                                }
                            },
                            onRename = { renameTarget = entry },
                            onDuplicate = { onDuplicateEntry(entry.relativePath) },
                            onDelete = { onDeleteEntry(entry.relativePath, entry.name) },
                            onInfo = {
                                scope.launch {
                                    infoTarget = Pair(entry, onGetAbsolutePath(entry.relativePath))
                                }
                            },
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.relativePath }) { entry ->
                        FileEntryCard(
                            entry = entry,
                            compact = false,
                            dateLabel = dateFormat.format(Date(entry.lastModifiedMs)),
                            onOpen = {
                                if (entry.isDirectory) {
                                    onNavigateFolder(entry.relativePath)
                                } else {
                                    scope.launch {
                                        val content = onReadFileContent(entry.relativePath)
                                        content.onSuccess { editorTarget = Pair(entry.name, it) }
                                    }
                                }
                            },
                            onRename = { renameTarget = entry },
                            onDuplicate = { onDuplicateEntry(entry.relativePath) },
                            onDelete = { onDeleteEntry(entry.relativePath, entry.name) },
                            onInfo = {
                                scope.launch {
                                    infoTarget = Pair(entry, onGetAbsolutePath(entry.relativePath))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    if (showNewFolderDialog) {
        var folderName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Nova Pasta") },
            text = {
                OutlinedTextField(
                    value = folderName,
                    onValueChange = { folderName = it },
                    label = { Text("Nome da pasta") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_folder_name_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (folderName.isNotBlank()) {
                            onCreateFolder(folderName)
                            showNewFolderDialog = false
                        }
                    }
                ) { Text("Criar") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancelar") }
            },
        )
    }

    editorTarget?.let { (initialName, initialBody) ->
        var name by remember { mutableStateOf(initialName) }
        var body by remember { mutableStateOf(initialBody) }
        AlertDialog(
            onDismissRequest = { editorTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(if (initialName.isBlank()) "Nova Nota / Arquivo" else "Editar: $initialName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nome (ex: nota.txt, log.md)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("editor_filename_input"),
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Conteúdo") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth().testTag("editor_content_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveTextFile(name, body)
                            editorTarget = null
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Salvar")
                }
            },
            dismissButton = {
                TextButton(onClick = { editorTarget = null }) { Text("Cancelar") }
            },
        )
    }

    renameTarget?.let { entry ->
        var newName by remember { mutableStateOf(entry.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Renomear") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank() && newName != entry.name) {
                        onRenameEntry(entry.relativePath, newName)
                    }
                    renameTarget = null
                }) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancelar") } },
        )
    }

    infoTarget?.let { (entry, absPath) ->
        AlertDialog(
            onDismissRequest = { infoTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Detalhes do Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nome: ${entry.name}", style = MaterialTheme.typography.bodyMedium)
                    Text("Tipo: ${if (entry.isDirectory) "Pasta" else entry.extension.uppercase().ifBlank { "Arquivo" }}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Tamanho: ${if (entry.isDirectory) "${entry.sizeBytes} item(ns)" else DeviceTelemetryProvider.formatBytes(entry.sizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text("Modificado: ${dateFormat.format(Date(entry.lastModifiedMs))}", style = MaterialTheme.typography.bodySmall)
                    Text("Caminho real: $absPath", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { infoTarget = null }) { Text("OK") } },
        )
    }
}

@Composable
private fun FileEntryCard(
    entry: FileEntry,
    compact: Boolean,
    dateLabel: String,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    var menuExpanded by remember { mutableStateOf(false) }

    val icon = when {
        entry.isDirectory -> Icons.Rounded.Folder
        entry.extension in listOf("jpg", "jpeg", "png", "webp", "gif") -> Icons.Rounded.Image
        entry.extension in listOf("json", "kt", "xml", "md", "html") -> Icons.Rounded.Code
        else -> Icons.Rounded.Description
    }
    val metaText = if (entry.isDirectory) "${entry.sizeBytes} item(ns)" else "${DeviceTelemetryProvider.formatBytes(entry.sizeBytes)} · $dateLabel"

    HoloCard(cornerRadius = 16.dp, onClick = onOpen, backgroundAlpha = 0.72f) {
        if (compact) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "Opções")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(text = { Text("Detalhes") }, leadingIcon = { Icon(Icons.Rounded.Info, null) }, onClick = { menuExpanded = false; onInfo() })
                            DropdownMenuItem(text = { Text("Renomear") }, leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) }, onClick = { menuExpanded = false; onRename() })
                            if (!entry.isDirectory) {
                                DropdownMenuItem(text = { Text("Duplicar") }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) }, onClick = { menuExpanded = false; onDuplicate() })
                            }
                            DropdownMenuItem(text = { Text("Excluir") }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menuExpanded = false; onDelete() })
                        }
                    }
                }
                Icon(icon, contentDescription = null, tint = if (entry.isDirectory) primary else MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp))
                Spacer(modifier = Modifier.height(6.dp))
                Text(entry.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(metaText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = if (entry.isDirectory) primary else MaterialTheme.colorScheme.secondary, modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(metaText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Opções de ${entry.name}")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Detalhes") }, leadingIcon = { Icon(Icons.Rounded.Info, null) }, onClick = { menuExpanded = false; onInfo() })
                        DropdownMenuItem(text = { Text("Renomear") }, leadingIcon = { Icon(Icons.Rounded.DriveFileRenameOutline, null) }, onClick = { menuExpanded = false; onRename() })
                        if (!entry.isDirectory) {
                            DropdownMenuItem(text = { Text("Duplicar") }, leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) }, onClick = { menuExpanded = false; onDuplicate() })
                        }
                        DropdownMenuItem(text = { Text("Excluir") }, leadingIcon = { Icon(Icons.Rounded.Delete, null) }, onClick = { menuExpanded = false; onDelete() })
                    }
                }
            }
        }
    }
}
