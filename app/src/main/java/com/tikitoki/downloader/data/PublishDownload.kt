package com.tikitoki.downloader.data

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Finish recording or roll back a published file even when the worker is cancelled. */
internal suspend fun <T> publishAndRecordDownload(
    publish: () -> T,
    record: suspend (T) -> Boolean,
    discard: (T) -> Unit,
): Boolean =
    withContext(NonCancellable) {
        val published = publish()
        var recorded = false
        try {
            recorded = record(published)
            recorded
        } finally {
            if (!recorded) runCatching { discard(published) }
        }
    }
