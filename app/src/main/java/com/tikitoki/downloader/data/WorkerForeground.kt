package com.tikitoki.downloader.data

import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import kotlinx.coroutines.CancellationException

/**
 * Android 12+ may refuse the foreground notification when the app is no longer on screen, which is
 * the usual case after sharing from another app. The download must go on without it, not fail.
 */
internal suspend fun CoroutineWorker.tryForeground(info: ForegroundInfo) {
    try {
        setForeground(info)
    } catch (e: CancellationException) {
        throw e
    } catch (e: IllegalStateException) {
        DiagnosticHistory.record(applicationContext, e.message)
    }
}
