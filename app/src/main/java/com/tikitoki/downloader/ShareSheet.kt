package com.tikitoki.downloader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tikitoki.downloader.data.FormatChoice
import com.tikitoki.downloader.data.VideoThumbnailResolver
import com.tikitoki.downloader.data.splitFormatLabel
import com.tikitoki.downloader.ui.ShareStage
import com.tikitoki.downloader.ui.ShareUiState
import com.tikitoki.downloader.ui.TechMuted
import com.tikitoki.downloader.ui.TechPanel
import com.tikitoki.downloader.ui.TechPink
import com.tikitoki.downloader.ui.TechPurple

/** The two big buttons work from the first moment; the list of qualities appears when it is ready. */
@Suppress("ktlint:standard:function-naming", "LongParameterList")
@Composable
internal fun ShareSheetContent(
    state: ShareUiState,
    platform: String,
    resolver: VideoThumbnailResolver?,
    onQuick: (audio: Boolean) -> Unit,
    onChoice: (FormatChoice) -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ShareHeader(state, platform, resolver)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val half = Modifier.weight(1f)
            QuickButton(R.string.share_video, R.string.share_video_hint, Icons.Outlined.VideoLibrary, half) {
                onQuick(false)
            }
            QuickButton(R.string.share_music, R.string.share_music_hint, Icons.Outlined.MusicNote, half) {
                onQuick(true)
            }
        }
        if (state.stage == ShareStage.FAILED) {
            Text(state.error.orEmpty(), color = TechMuted, style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.format_retry))
            }
        }
        if (state.choices.isNotEmpty()) {
            Text(stringResource(R.string.share_choose_quality), color = TechMuted)
            state.choices.forEach { choice -> ChoiceRow(choice) { onChoice(choice) } }
        }
    }
}

@Suppress("ktlint:standard:function-naming")
@Composable
private fun ShareHeader(
    state: ShareUiState,
    platform: String,
    resolver: VideoThumbnailResolver?,
) {
    val entry = state.entry
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (entry != null && resolver != null) {
            VideoThumbnail(entry, resolver, Modifier.size(72.dp), deferLookup = true)
        } else if (state.stage == ShareStage.READING || state.stage == ShareStage.UPDATING_ENGINE) {
            CircularProgressIndicator(Modifier.size(32.dp), color = TechPink)
        }
        Column(Modifier.weight(1f)) {
            Text(
                entry?.title ?: stringResource(R.string.share_from, platform),
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val status =
                when (state.stage) {
                    ShareStage.UPDATING_ENGINE -> R.string.share_updating
                    ShareStage.READING -> R.string.share_reading
                    ShareStage.READY, ShareStage.FAILED -> null
                }
            if (status != null) {
                Text(stringResource(status), color = TechMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Suppress("ktlint:standard:function-naming")
@Composable
private fun QuickButton(
    title: Int,
    hint: Int,
    icon: ImageVector,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp), color = TechPurple) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
            Text(stringResource(title), color = Color.White, fontWeight = FontWeight.Bold)
            Text(stringResource(hint), color = TechPink, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Suppress("ktlint:standard:function-naming")
@Composable
private fun ChoiceRow(
    choice: FormatChoice,
    onClick: () -> Unit,
) {
    val (title, size) = splitFormatLabel(choice.label)
    Surface(shape = RoundedCornerShape(12.dp), color = TechPanel, border = BorderStroke(1.dp, TechPurple)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (choice.isAudio) Icons.Outlined.MusicNote else Icons.Outlined.VideoLibrary,
                contentDescription = null,
                tint = TechMuted,
            )
            Text(title, color = Color.White, modifier = Modifier.weight(1f))
            if (size != null) Text(size, color = TechMuted, style = MaterialTheme.typography.bodySmall)
            Icon(Icons.Outlined.Download, contentDescription = null, tint = TechPink)
        }
    }
}
