package com.tikitoki.downloader.ui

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

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
internal fun RockolaNativeAudio() {
    val context = LocalContext.current
    val player =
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
                                uris.distinct().map { uri ->
                                    val name =
                                        runCatching {
                                            context.contentResolver
                                                .query(
                                                    uri,
                                                    arrayOf(OpenableColumns.DISPLAY_NAME),
                                                    null,
                                                    null,
                                                    null,
                                                )?.use { cursor ->
                                                    if (cursor.moveToFirst()) cursor.getString(0) else null
                                                }
                                        }.getOrNull() ?: "Archivo de audio"
                                    MediaItem
                                        .Builder()
                                        .setUri(uri)
                                        .setMediaMetadata(MediaMetadata.Builder().setTitle(name).build())
                                        .build()
                                }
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, color = RockolaColors.Text)
        Button(onClick = { picker.launch(arrayOf("audio/*")) }, enabled = !importing) { Text("Abrir música local") }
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
            Button(onClick = { player.seekToNextMediaItem() }, enabled = player.hasNextMediaItem()) { Text("Siguiente") }
        }
        if (error.isNotEmpty()) Text(error, color = RockolaColors.Text)
        val effect = equalizer
        if (effect != null && levels.isNotEmpty()) {
            Text("Ecualizador del dispositivo", color = RockolaColors.Text)
            val range = effect.bandLevelRange
            levels.forEachIndexed { index, level ->
                Text("${effect.getCenterFreq(index.toShort()) / 1000} Hz · ${level / 100f} dB", color = RockolaColors.Text)
                Slider(value = level.toFloat(), valueRange = range[0].toFloat()..range[1].toFloat(), onValueChange = { value ->
                    runCatching { effect.setBandLevel(index.toShort(), value.toInt().toShort()) }.onSuccess {
                        levels = levels.mapIndexed { i, old -> if (i == index) value.toInt().toShort() else old }
                    }
                })
            }
        } else {
            Text("Ecualizador no disponible en esta sesión", color = RockolaColors.Muted)
        }
    }
}
