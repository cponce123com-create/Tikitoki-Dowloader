package com.tikitoki.downloader

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.tikitoki.downloader.data.DownloadDatabase
import com.tikitoki.downloader.data.DownloadQueue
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
