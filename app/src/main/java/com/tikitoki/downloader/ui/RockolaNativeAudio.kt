package com.tikitoki.downloader.ui

import android.content.Context
import android.media.audiofx.Equalizer
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("ktlint:standard:function-naming")
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun RockolaNativeAudio() {
    val context = LocalContext.current
    val player = rememberNativeAudioPlayer(context)
    val scope = rememberCoroutineScope()
    var importing by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("Selecciona música del teléfono") }
    var error by remember { mutableStateOf("") }
    var equalizer by remember { mutableStateOf<Equalizer?>(null) }
    var levels by remember { mutableStateOf(emptyList<Short>()) }

    fun attachEqualizer(session: Int) {
        equalizer?.release()
        equalizer = null
        levels = emptyList()
        if (session <= 0) return
        runCatching {
            val effect = Equalizer(0, session)
            equalizer = effect
            effect.enabled = true
            levels = List(effect.numberOfBands.toInt()) { effect.getBandLevel(it.toShort()) }
        }.onFailure {
            equalizer?.release()
            equalizer = null
        }
    }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    playing = isPlaying
                }

                override fun onMediaItemTransition(
                    mediaItem: MediaItem?,
                    reason: Int,
                ) {
                    title = mediaItem?.mediaMetadata?.title?.toString() ?: "Sin canción"
                    if (mediaItem != null) error = ""
                }

                override fun onPlayerError(exception: androidx.media3.common.PlaybackException) {
                    error = "No se pudo reproducir este archivo."
                }
            }
        player.addListener(listener)
        val audioListener =
            object : androidx.media3.exoplayer.analytics.AnalyticsListener {
                override fun onAudioSessionIdChanged(
                    eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                    audioSessionId: Int,
                ) {
                    attachEqualizer(audioSessionId)
                }
            }
        player.addAnalyticsListener(audioListener)
        attachEqualizer(player.audioSessionId)
        onDispose {
            player.removeListener(listener)
            player.removeAnalyticsListener(audioListener)
            equalizer?.release()
            player.release()
        }
    }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
            if (uris.isNotEmpty()) {
                error = ""
                importing = true
                scope.launch {
                    try {
                        val items =
                            withContext(Dispatchers.IO) {
                                uris.distinct().map { uri -> audioItem(context, uri) }
                            }
                        player.setMediaItems(items)
                        player.prepare()
                        player.play()
                    } finally {
                        importing = false
                    }
                }
            }
        }
    NativeAudioControls(
        player = player,
        title = title,
        error = error,
        importing = importing,
        playing = playing,
        equalizer = equalizer,
        levels = levels,
        onOpen = { picker.launch(arrayOf("audio/*")) },
        onLevelsChanged = { levels = it },
        hasNext = rememberHasNextMediaItem(player),
    )
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun rememberNativeAudioPlayer(context: Context): ExoPlayer =
    remember(context) {
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(
                AudioAttributes
                    .Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            setHandleAudioBecomingNoisy(true)
        }
    }

@Suppress("ktlint:standard:function-naming", "LongParameterList")
@Composable
private fun NativeAudioControls(
    player: ExoPlayer,
    title: String,
    error: String,
    importing: Boolean,
    playing: Boolean,
    equalizer: Equalizer?,
    levels: List<Short>,
    onOpen: () -> Unit,
    onLevelsChanged: (List<Short>) -> Unit,
    hasNext: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = RockolaColors.Text)
        Button(onClick = onOpen, enabled = !importing) { Text("Abrir música local") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
                    player.pause()
                } else {
                    if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
                    player.play()
                }
            }, enabled = player.mediaItemCount > 0) {
                Text(if (playing) "Pausar" else "Reproducir")
            }
            Button(onClick = { player.seekToNextMediaItem() }, enabled = hasNext) {
                Text("Siguiente")
            }
        }
        if (error.isNotEmpty()) Text(error, color = RockolaColors.Text)
        EqualizerControls(equalizer, levels, onLevelsChanged)
    }
}

private fun audioItem(
    context: Context,
    uri: Uri,
): MediaItem {
    val name =
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: "Archivo de audio"
    return MediaItem
        .Builder()
        .setUri(uri)
        .setMediaMetadata(MediaMetadata.Builder().setTitle(name).build())
        .build()
}

@Suppress("ktlint:standard:function-naming")
@Composable
private fun EqualizerControls(
    effect: Equalizer?,
    levels: List<Short>,
    onLevelsChanged: (List<Short>) -> Unit,
) {
    if (effect == null || levels.isEmpty()) {
        Text("Ecualizador no disponible en esta sesión", color = RockolaColors.Muted)
        return
    }
    Text("Ecualizador del dispositivo", color = RockolaColors.Text)
    val range = effect.bandLevelRange
    levels.forEachIndexed { index, level ->
        val frequency = effect.getCenterFreq(index.toShort()) / MILLIFREQUENCY_PER_HERTZ
        val decibels = level / MILLIBELS_PER_DECIBEL
        Text("$frequency Hz · $decibels dB", color = RockolaColors.Text)
        Slider(
            value = level.toFloat(),
            valueRange = range[0].toFloat()..range[1].toFloat(),
            onValueChange = { value ->
                val newLevel = value.toInt().toShort()
                runCatching { effect.setBandLevel(index.toShort(), newLevel) }.onSuccess {
                    onLevelsChanged(levels.mapIndexed { i, old -> if (i == index) newLevel else old })
                }
            },
        )
    }
}

private const val MILLIFREQUENCY_PER_HERTZ = 1000
private const val MILLIBELS_PER_DECIBEL = 100f
