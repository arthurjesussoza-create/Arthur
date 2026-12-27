package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.EqPreset
import com.example.model.MusicPlayerState
import com.example.model.TrackItem
import com.example.ui.components.HoloCard
import com.example.ui.components.HoloOrbVisualizer
import com.example.ui.components.OsTopBar
import java.util.Locale

@Composable
fun MusicScreen(
    tracks: List<TrackItem>,
    musicState: MusicPlayerState,
    eqPreset: EqPreset,
    onSelectTrack: (Int) -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Int) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSelectEq: (EqPreset) -> Unit,
    onImportAudio: (Uri) -> Unit,
    onBackToOs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBackToOs)
    val primary = MaterialTheme.colorScheme.primary
    val currentTrack = tracks.getOrNull(musicState.currentTrackIndex)

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(onImportAudio)
    }

    val previewArt = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_rat_music_art_1798344057400)
    } else null

    Column(modifier = modifier.fillMaxSize()) {
        OsTopBar(
            title = "RAT Music",
            subtitle = if (currentTrack?.isCustomLocalFile == true) "ARQUIVO LOCAL DO APARELHO" else "SINTETIZADOR AMBIENTE NATIVO",
            onBack = onBackToOs,
            trailing = {
                IconButton(
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.testTag("music_import_audio_button"),
                ) {
                    Icon(Icons.Rounded.AudioFile, contentDescription = "Abrir áudio local", tint = primary)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                HoloCard(cornerRadius = 26.dp, backgroundAlpha = 0.78f) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Visualizer + Generated Album Art
                        Box(
                            modifier = Modifier.size(210.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            HoloOrbVisualizer(
                                isActive = musicState.isPlaying,
                                modifier = Modifier.fillMaxSize(),
                            )
                            AsyncImage(
                                model = R.drawable.img_rat_music_art_1798344057400,
                                contentDescription = "Arte acústica RAT Music",
                                placeholder = previewArt,
                                error = previewArt,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(134.dp)
                                    .clip(CircleShape),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = currentTrack?.title ?: "Selecione uma faixa",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = currentTrack?.artist ?: "RAT Synth Lab",
                            style = MaterialTheme.typography.bodyMedium,
                            color = primary,
                        )

                        musicState.statusMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Slider(
                            value = musicState.elapsedSec.toFloat(),
                            onValueChange = { onSeek(it.toInt()) },
                            valueRange = 0f..musicState.durationSec.coerceAtLeast(1).toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = primary,
                                activeTrackColor = primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("music_seek_slider"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatTime(musicState.elapsedSec), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatTime(musicState.durationSec), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onToggleShuffle,
                                modifier = Modifier.testTag("music_shuffle_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Shuffle,
                                    contentDescription = "Aleatório",
                                    tint = if (musicState.shuffleEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = onPrev,
                                modifier = Modifier.testTag("music_prev_button"),
                            ) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(30.dp))
                            }
                            Surface(
                                onClick = onTogglePlay,
                                shape = CircleShape,
                                color = primary,
                                modifier = Modifier.size(60.dp).testTag("music_play_pause_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (musicState.isPlaying) "Pausar" else "Reproduzir",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onNext,
                                modifier = Modifier.testTag("music_next_button"),
                            ) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Próxima", tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(30.dp))
                            }
                            IconButton(
                                onClick = onToggleRepeat,
                                modifier = Modifier.testTag("music_repeat_button"),
                            ) {
                                Icon(
                                    Icons.Rounded.Repeat,
                                    contentDescription = "Repetir",
                                    tint = if (musicState.repeatEnabled) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Volume", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = musicState.volume,
                                onValueChange = onVolumeChange,
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = primary,
                                    activeTrackColor = primary,
                                ),
                                modifier = Modifier.weight(1f).testTag("music_volume_slider"),
                            )
                        }
                    }
                }
            }

            // Equalizer Preset Bar
            item {
                HoloCard(cornerRadius = 18.dp, backgroundAlpha = 0.72f) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("EQUALIZADOR HARMÔNICO (SYNTH)", style = MaterialTheme.typography.labelMedium, color = primary)
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(EqPreset.entries) { preset ->
                                FilterChip(
                                    selected = eqPreset == preset,
                                    onClick = { onSelectEq(preset) },
                                    label = { Text(preset.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("BIBLIOTECA (${tracks.size})", style = MaterialTheme.typography.labelMedium, color = primary)
            }

            itemsIndexed(tracks, key = { _, item -> item.id }) { idx, track ->
                val selected = idx == musicState.currentTrackIndex
                Surface(
                    onClick = { onSelectTrack(idx) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.68f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.testTag("track_row_$idx"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (selected) primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (track.isCustomLocalFile) Icons.Rounded.AudioFile else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (selected) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatTime(track.durationSec), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private fun formatTime(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", safe / 60, safe % 60)
}
