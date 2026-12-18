package com.tikitoki.downloader.data

import android.content.Context
import android.os.Build
import java.io.File

/**
 * Keeps the stack trace of the last crash so the user can copy it the next time the app opens.
 * Nothing leaves the phone: the report is stored in the app's private files and only shared
 * when the user copies it.
 */
internal object CrashReport {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 12_000
    private const val HEADER_LINES = 3

    fun install(context: Context) {
        val folder = context.filesDir
        val version = appVersion(context)
        val device = "Android ${Build.VERSION.SDK_INT} · ${Build.MANUFACTURER} ${Build.MODEL}"
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { File(folder, FILE_NAME).writeText(report(version, device, thread.name, error)) }
            previous?.uncaughtException(thread, error)
        }
    }

    /** Returns the pending report once and removes it. */
    fun takePending(context: Context): String? {
        val file = File(context.filesDir, FILE_NAME)
        val text = runCatching { file.takeIf { it.exists() }?.readText() }.getOrNull()
        file.delete()
        return text?.takeIf { it.isNotBlank() }
    }

    /** The exception line of a report, for the diagnostic history. */
    fun summary(report: String): String? = report.lineSequence().drop(HEADER_LINES).firstOrNull()

    internal fun report(
        version: String,
        device: String,
        threadName: String,
        error: Throwable,
    ): String {
        val text =
            buildString {
                appendLine("Baja.pe $version")
                appendLine(device)
                appendLine("Hilo: $threadName")
                append(error.stackTraceToString())
            }
        return text.take(MAX_CHARS)
    }

    @Suppress("DEPRECATION")
    private fun appVersion(context: Context): String =
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "?"
}
