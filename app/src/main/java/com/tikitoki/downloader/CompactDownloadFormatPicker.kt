package com.tikitoki.downloader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tikitoki.downloader.data.DownloadFormatPlan
import com.tikitoki.downloader.data.FormatChoice
import com.tikitoki.downloader.data.FormatFailures
import com.tikitoki.downloader.data.FormatInspection
import com.tikitoki.downloader.data.FormatOptions
import com.tikitoki.downloader.data.VideoEntry
import com.tikitoki.downloader.data.checkDownloadFormats
import com.tikitoki.downloader.data.downloadFormatPlans
import com.tikitoki.downloader.data.splitFormatLabel
import com.tikitoki.downloader.ui.TechMuted
import com.tikitoki.downloader.ui.TechPrimaryButton
import com.tikitoki.downloader.ui.TechPurple

private const val SHEET_HEIGHT_FRACTION = 0.92f

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
internal fun DownloadFormatSheetContent(
    videos: List<VideoEntry>,
    saved: String?,
    readFormats: suspend (VideoEntry, Boolean) -> List<FormatChoice>?,
    preview: @Composable () -> Unit,
    onConfirm: (DownloadFormatPlan, Boolean) -> Unit,
) {
    var inspected by remember(videos) { mutableStateOf(emptyList<FormatInspection>()) }
    var showAll by remember(videos) { mutableStateOf(false) }
    var revision by remember(videos) { mutableStateOf(0) }
    LaunchedEffect(videos, showAll, revision) {
        checkDownloadFormats(videos, { readFormats(it, showAll) }) { inspected = it }
    }
    val batch = videos.size > 1
    val plans = remember(inspected, batch) { downloadFormatPlans(inspected, batch) }
    var filter by remember(videos) { mutableStateOf<Boolean?>(null) }
    var selectedId by remember(videos) { mutableStateOf<String?>(null) }
    var rememberFormat by remember(videos) { mutableStateOf(false) }
    val visible = plans.filter { filter == null || it.choice.isAudio == filter }
    val selected = selectDownloadPlan(visible, selectedId, saved)
    val checking = inspected.size < videos.size
    val failed = inspected.count { it.choices == null }

    Column(
        Modifier.fillMaxWidth().fillMaxHeight(SHEET_HEIGHT_FRACTION).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.format_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            preview()
            FormatTabs(filter, onTabSelect = { filter = it })
            FormatStatus(visible, filter == true, inspected, videos.size)
            FormatGroups(visible, selected, onSelect = { selectedId = it.choice.id })
            if (!checking && failed > 0) {
                OutlinedButton(onClick = {
                    inspected = emptyList()
                    revision++
                }) {
                    Text(stringResource(R.string.format_retry))
                }
            }
            if (!checking) {
                OutlinedButton(
                    onClick = {
                        inspected = emptyList()
                        selectedId = null
                        showAll = !showAll
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(if (showAll) R.string.format_fewer else R.string.format_more))
                }
            }
        }
        DownloadFormatActions(selected, videos.size, rememberFormat, { rememberFormat = it }, onConfirm)
    }
}

private fun selectDownloadPlan(
    plans: List<DownloadFormatPlan>,
    selectedId: String?,
    saved: String?,
): DownloadFormatPlan? {
    if (plans.isEmpty()) return null
    val id =
        selectedId?.takeIf { chosen -> plans.any { it.choice.id == chosen } }
            ?: FormatOptions.preferred(plans.map { it.choice }, saved, compact = true).id
    return plans.first { it.choice.id == id }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun FormatTabs(
    filter: Boolean?,
    onTabSelect: (Boolean?) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = filter == null,
            onClick = { onTabSelect(null) },
            label = { Text(stringResource(R.string.format_all)) },
        )
        FilterChip(
            selected = filter == false,
            onClick = { onTabSelect(false) },
            label = { Text(stringResource(R.string.format_video_type)) },
        )
        FilterChip(
            selected = filter == true,
            onClick = { onTabSelect(true) },
            label = { Text(stringResource(R.string.format_audio_type)) },
        )
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun FormatStatus(
    visible: List<DownloadFormatPlan>,
    audio: Boolean,
    inspected: List<FormatInspection>,
    total: Int,
) {
    val checking = inspected.size < total
    val failed = inspected.count { it.choices == null }
    if (checking) CircularProgressIndicator(color = TechPurple)
    if (total > 1) {
        Text(stringResource(R.string.format_check_progress, inspected.size, total), color = TechMuted)
        if (failed > 0) Text(stringResource(R.string.format_check_unverified, failed), color = TechMuted)
    }
    if (!checking && visible.isEmpty()) {
        val empty =
            when {
                failed == total -> R.string.format_check_failed
                audio -> R.string.format_no_audio
                else -> R.string.format_no_video
            }
        Text(stringResource(empty), color = TechMuted)
        // Show the real cause so it can be reported, not only "try again".
        val reason = inspected.firstNotNullOfOrNull { FormatFailures.message(it.video.id) }
        if (failed == total && reason != null) {
            SelectionContainer {
                Text(reason, color = TechMuted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun FormatGroups(
    plans: List<DownloadFormatPlan>,
    selected: DownloadFormatPlan?,
    onSelect: (DownloadFormatPlan) -> Unit,
) {
    val audio = plans.filter { it.choice.isAudio }
    val video = plans.filterNot { it.choice.isAudio }
    if (audio.isNotEmpty()) {
        Text(stringResource(R.string.format_music_section), color = TechMuted)
        FormatRows(audio, selected, onSelect)
    }
    if (video.isNotEmpty()) {
        Text(stringResource(R.string.format_video_section), color = TechMuted)
        FormatRows(video, selected, onSelect)
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun FormatRows(
    options: List<DownloadFormatPlan>,
    selected: DownloadFormatPlan?,
    onSelect: (DownloadFormatPlan) -> Unit,
) {
    for (plan in options) {
        val checked = plan.choice.id == selected?.choice?.id
        Row(
            modifier =
                Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(
                    selected = checked,
                    onClick = { onSelect(plan) },
                    role = Role.RadioButton,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (plan.choice.isAudio) Icons.Outlined.MusicNote else Icons.Outlined.VideoLibrary,
                contentDescription = null,
                tint = TechMuted,
                modifier = Modifier.padding(end = 10.dp),
            )
            val (title, size) = splitFormatLabel(plan.choice.label)
            Text(title, modifier = Modifier.weight(1f))
            if (size != null) Text(size, color = TechMuted)
            RadioButton(selected = checked, onClick = null)
        }
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun DownloadFormatActions(
    selected: DownloadFormatPlan?,
    total: Int,
    rememberFormat: Boolean,
    onRemember: (Boolean) -> Unit,
    onConfirm: (DownloadFormatPlan, Boolean) -> Unit,
) {
    if (selected != null && selected.downloads.size < total) {
        Text(stringResource(R.string.format_partial_download, selected.downloads.size, total), color = TechMuted)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = rememberFormat, onCheckedChange = onRemember, enabled = selected != null)
        Text(stringResource(R.string.format_remember))
    }
    TechPrimaryButton(
        stringResource(R.string.format_download),
        icon = Icons.Outlined.Download,
        enabled = selected != null,
        modifier = Modifier.fillMaxWidth(),
        onClick = { selected?.let { onConfirm(it, rememberFormat) } },
    )
    Spacer(Modifier.height(18.dp))
}
