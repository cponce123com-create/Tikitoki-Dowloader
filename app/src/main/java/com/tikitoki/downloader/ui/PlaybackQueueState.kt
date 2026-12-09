package com.tikitoki.downloader.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.media3.common.Player

/** Keep the next button in sync even when adjacent items have identical metadata. */
@Composable
internal fun rememberHasNextMediaItem(player: Player): Boolean {
    var hasNext by remember(player) { mutableStateOf(player.hasNextMediaItem()) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onEvents(
                    player: Player,
                    events: Player.Events,
                ) {
                    hasNext = player.hasNextMediaItem()
                }
            }
        player.addListener(listener)
        hasNext = player.hasNextMediaItem()
        onDispose { player.removeListener(listener) }
    }
    return hasNext
}
