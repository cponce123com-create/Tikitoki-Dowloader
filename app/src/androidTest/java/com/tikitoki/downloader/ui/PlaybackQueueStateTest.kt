package com.tikitoki.downloader.ui

import android.content.Context
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackQueueStateTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun nextButtonUpdatesWhenIdenticalTitlesReachLastItem() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        lateinit var player: ExoPlayer
        compose.runOnIdle { player = ExoPlayer.Builder(context).build() }
        try {
            compose.setContent {
                Button(onClick = {}, enabled = rememberHasNextMediaItem(player)) { Text("Siguiente") }
            }
            val metadata = MediaMetadata.Builder().setTitle("Mismo nombre").build()
            val items =
                listOf(
                    MediaItem
                        .Builder()
                        .setUri("file:///one.mp3")
                        .setMediaMetadata(metadata)
                        .build(),
                    MediaItem
                        .Builder()
                        .setUri("file:///two.mp3")
                        .setMediaMetadata(metadata)
                        .build(),
                )
            compose.runOnIdle { player.setMediaItems(items) }
            compose.onNodeWithText("Siguiente").assertIsEnabled()
            compose.runOnIdle { player.seekToNextMediaItem() }
            compose.onNodeWithText("Siguiente").assertIsNotEnabled()
            compose.runOnIdle { player.seekToPreviousMediaItem() }
            compose.onNodeWithText("Siguiente").assertIsEnabled()
        } finally {
            compose.runOnIdle { player.release() }
        }
    }
}
