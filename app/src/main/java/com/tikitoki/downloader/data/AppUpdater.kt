package com.tikitoki.downloader.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.tikitoki.downloader.R
import com.tikitoki.downloader.domain.AppVersion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

internal data class AppRelease(
    val version: String,
    val url: String,
)

/** Baja.pe is not on Google Play, so it has to tell people itself when there is a new version. */
internal object AppUpdater {
    private const val PREFS = "tikitoki_app_update"
    private const val LAST_CHECK = "last_check"
    private const val VERSION = "version"
    private const val APK = "url"
    private const val SNOOZED_UNTIL = "snoozed_until"
    private const val NOTIFIED = "notified"
    private const val CHANNEL = "tikitoki_app_update"
    private const val NOTICE_ID = 903
    private const val CHECK_HOURS = 12L
    private const val SNOOZE_DAYS = 2L
    private const val TIMEOUT_MS = 10_000
    private val mutableAvailable = MutableStateFlow<AppRelease?>(null)

    /** Newer public version, or null when this one is current. */
    val available: StateFlow<AppRelease?> = mutableAvailable

    /** Asks GitHub at most twice a day unless [force]. Call it from a background thread. */
    @Synchronized
    fun check(
        context: Context,
        force: Boolean = false,
    ): AppRelease? {
        val prefs = prefs(context)
        val now = System.currentTimeMillis()
        val elapsed = now - prefs.getLong(LAST_CHECK, 0L)
        if (force || elapsed < 0L || elapsed >= TimeUnit.HOURS.toMillis(CHECK_HOURS)) {
            val release = latest()
            prefs
                .edit()
                .putLong(LAST_CHECK, now)
                .putString(VERSION, release?.version)
                .putString(APK, release?.url)
                .apply()
        }
        return known(context).also { mutableAvailable.value = it }
    }

    /** Same as [check], but being offline or without permission is not an error worth showing. */
    fun checkQuietly(context: Context): AppRelease? =
        try {
            check(context)
        } catch (e: IOException) {
            DiagnosticHistory.record(context, e.message)
            known(context).also { mutableAvailable.value = it }
        }

    fun snoozed(context: Context): Boolean = System.currentTimeMillis() < prefs(context).getLong(SNOOZED_UNTIL, 0L)

    fun snooze(context: Context) {
        val until = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(SNOOZE_DAYS)
        prefs(context).edit().putLong(SNOOZED_UNTIL, until).apply()
    }

    /** One notification per version, for people who only use the share window and never open the app. */
    fun notifyOnce(context: Context) {
        val release = checkQuietly(context) ?: return
        val prefs = prefs(context)
        val manager = NotificationManagerCompat.from(context)
        if (prefs.getString(NOTIFIED, null) == release.version || !canPostNotifications(context)) return
        val system = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        system.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.app_update_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val open =
            PendingIntent.getActivity(
                context,
                NOTICE_ID,
                notificationLaunchIntent(context),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notice =
            NotificationCompat
                .Builder(context, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(context.getString(R.string.app_update_title, release.version))
                .setContentText(context.getString(R.string.app_update_notice))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        try {
            manager.notify(NOTICE_ID, notice)
            prefs.edit().putString(NOTIFIED, release.version).apply()
        } catch (e: SecurityException) {
            DiagnosticHistory.record(context, e.message)
        }
    }

    private fun known(context: Context): AppRelease? {
        val prefs = prefs(context)
        val version = prefs.getString(VERSION, null)
        val url = prefs.getString(APK, null)
        val installed = context.packageManager.getPackageInfo(context.packageName, 0).versionName
        return if (version != null && url != null && AppVersion.isNewer(version, installed.orEmpty())) {
            AppRelease(version, url)
        } else {
            null
        }
    }

    /** A tag without its APK (a release still being prepared) does not count as available. */
    private fun latest(): AppRelease? {
        val version = AppVersion.fromRedirect(redirectOf("${AppVersion.RELEASES}/latest"))
        val url = version?.let { AppVersion.apkUrl(it, Build.SUPPORTED_ABIS.toList()) }
        return if (version != null && url != null && redirectOf(url) != null) AppRelease(version, url) else null
    }

    private fun redirectOf(address: String): String? {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.instanceFollowRedirects = false
        connection.requestMethod = "HEAD"
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        try {
            val moved = connection.responseCode == HttpURLConnection.HTTP_MOVED_TEMP
            return if (moved) connection.getHeaderField("Location") else null
        } finally {
            connection.disconnect()
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
