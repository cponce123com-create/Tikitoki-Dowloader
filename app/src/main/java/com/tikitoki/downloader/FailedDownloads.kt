package com.tikitoki.downloader

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tikitoki.downloader.data.DownloadDatabase
import com.tikitoki.downloader.data.DownloadQueue
import com.tikitoki.downloader.data.DownloadRecord
import com.tikitoki.downloader.data.failureMessage
import com.tikitoki.downloader.ui.TechBorder
import com.tikitoki.downloader.ui.TechMuted
import com.tikitoki.downloader.ui.TechPanel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What the user can do with failed downloads; a null ID means all of them. */
internal class FailedActions(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    fun retry(id: String? = null) {
        scope.launch { DownloadQueue.retryFailed(context, id) }
    }

    fun remove(id: String? = null) {
        scope.launch {
            val dao = DownloadDatabase.get(context).downloads()
            if (id == null) dao.clearFailed() else dao.clearFailedItem(id)
        }
    }
}

@Composable
internal fun rememberFailedActions(): FailedActions {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    return remember(context, scope) { FailedActions(context, scope) }
}

/** Failed downloads stay visible in the queue, with the reason, until they are retried or removed. */
internal fun LazyListScope.failedDownloads(
    failed: List<DownloadRecord>,
    actions: FailedActions,
) {
    if (failed.isEmpty()) return
    item(key = "failed-header") {
        Column(Modifier.padding(top = 8.dp)) {
            Text(
                stringResource(R.string.queue_failed_title, failed.size),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (failed.size > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { actions.retry() }) { Text(stringResource(R.string.queue_retry_all)) }
                    OutlinedButton(onClick = { actions.remove() }) { Text(stringResource(R.string.queue_remove_all)) }
                }
            }
        }
    }
    items(failed, key = { "failed-${it.videoId}" }) { record ->
        FailedDownloadCard(
            record,
            onRetry = { actions.retry(record.videoId) },
            onRemove = { actions.remove(record.videoId) },
        )
    }
}

@Suppress("ktlint:standard:function-naming")
@Composable
internal fun FailedDownloadCard(
    record: DownloadRecord,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = TechPanel,
        border = BorderStroke(1.dp, TechBorder),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                record.title,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                failureMessage(LocalContext.current, record.error),
                color = TechMuted,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRetry) { Text(stringResource(R.string.tools_retry)) }
                TextButton(onClick = onRemove) { Text(stringResource(R.string.queue_remove)) }
            }
        }
    }
}
