package com.tikitoki.downloader.data

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tikitoki.downloader.R
import com.tikitoki.downloader.domain.PlaybackKind

internal fun canPostNotifications(context: Context): Boolean {
    val granted =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
}

/** Summary without the zeros: "5 descargadas · 1 con error". */
internal fun batchSummary(batch: BatchSummary): String =
    listOf(
        batch.completed to "descargadas",
        batch.failed to "con error",
        batch.cancelled to "canceladas",
        batch.duplicates to "repetidas",
    ).filter { (count, _) -> count > 0 }.joinToString(" · ") { (count, label) -> "$count $label" }

/** Posts at most one notice for each completed batch. The in-app summary remains independent. */
object CompletionNotifier {
    private const val CHANNEL = "tikitoki_completions"
    private val lock = Any()

    suspend fun notifyFinished(
        context: Context,
        batchIds: List<String>,
    ) {
        if (batchIds.isEmpty() || !DownloadSettings.notifyCompletion(context) || !canPostNotifications(context)) return
        val dao = DownloadDatabase.get(context).downloads()
        // The user already knows about what was cancelled by hand.
        val batches = dao.finishedBatches(batchIds).filter { it.completed + it.failed > 0 }
        val notices =
            batches.map { batch ->
                val single = if (batch.total == 1) dao.firstOfBatch(batch.batchId) else null
                batch.batchId to if (single == null) summary(context, batch) else result(context, single)
            }
        if (notices.isNotEmpty()) post(context, notices)
    }

    private fun post(
        context: Context,
        notices: List<Pair<String, Notification>>,
    ) {
        val prefs = context.getSharedPreferences("tikitoki_completion_notices", Context.MODE_PRIVATE)
        synchronized(lock) {
            val sent = prefs.getStringSet("sent", emptySet()).orEmpty().toMutableSet()
            notices.filter { (id, _) -> id !in sent }.forEach { (id, notice) ->
                try {
                    NotificationManagerCompat.from(context).notify("tikitoki_batch_$id", 0, notice)
                    sent.add(id)
                } catch (_: SecurityException) {
                    // Notification permission can be revoked at any time.
                }
            }
            prefs.edit().putStringSet("sent", sent).apply()
        }
    }

    private fun summary(
        context: Context,
        batch: BatchSummary,
    ): Notification =
        builder(context)
            .setContentTitle(context.getString(R.string.notice_finished))
            .setContentText(batchSummary(batch))
            .setContentIntent(activity(context, notificationLaunchIntent(context), batch.batchId))
            .build()

    /** One download: its title, and direct access to the file. */
    internal fun result(
        context: Context,
        record: DownloadRecord,
    ): Notification {
        val audio = PlaybackKind.isAudio(record.formatId, null, record.savedUri)
        // Android does not let other apps read file:// addresses (Android 8 and 9).
        val uri = record.savedUri?.let(Uri::parse)?.takeIf { it.scheme == "content" }
        val app = activity(context, notificationLaunchIntent(context), record.videoId)
        val notice = builder(context)
        if (record.status != DownloadState.COMPLETED) {
            val reason = failureMessage(context, record.error)
            notice
                .setContentTitle(context.getString(R.string.notice_failed, record.title))
                .setContentText(reason)
                .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
                .setContentIntent(app)
        } else {
            val ready = if (audio) R.string.notice_music_ready else R.string.notice_video_ready
            notice.setContentTitle(record.title).setContentText(context.getString(ready))
            if (uri == null) {
                notice.setContentIntent(app)
            } else {
                val mime = context.contentResolver.getType(uri) ?: if (audio) "audio/mpeg" else "video/mp4"
                val open = activity(context, openIntent(uri, mime), record.videoId)
                val share = activity(context, shareIntent(uri, mime), record.videoId)
                notice
                    .setContentIntent(open)
                    .addAction(0, context.getString(R.string.notice_open), open)
                    .addAction(0, context.getString(R.string.notice_share), share)
            }
        }
        return notice.build()
    }

    private fun openIntent(
        uri: Uri,
        mime: String,
    ): Intent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)

    private fun shareIntent(
        uri: Uri,
        mime: String,
    ): Intent {
        val send =
            Intent(Intent.ACTION_SEND)
                .setType(mime)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        return Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** [key] keeps the intents of two notices apart: extras alone do not make them different. */
    private fun activity(
        context: Context,
        intent: Intent,
        key: String,
    ): PendingIntent =
        PendingIntent.getActivity(
            context,
            key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun builder(context: Context): NotificationCompat.Builder {
        val system = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        system.createNotificationChannel(
            NotificationChannel(CHANNEL, "Descargas terminadas", NotificationManager.IMPORTANCE_DEFAULT),
        )
        return NotificationCompat
            .Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setAutoCancel(true)
    }
}
