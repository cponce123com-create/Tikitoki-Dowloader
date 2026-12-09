package com.tikitoki.downloader.data

import android.content.Context

/** Keep only exception and code locations, never messages, URLs or user input. */
internal object CrashSummary {
    private const val PREFS = "crash_summary"
    private const val KEY = "last"
    private const val MAX_FRAMES = 8
    private const val MAX_NAME_LENGTH = 180

    internal fun summarize(error: Throwable): String {
        val safeName = Regex("[^A-Za-z0-9_.$]")
        val frames =
            error.stackTrace.take(MAX_FRAMES).map { frame ->
                val name = "${frame.className}.${frame.methodName}".replace(safeName, "?").take(MAX_NAME_LENGTH)
                "$name:${frame.lineNumber}"
            }
        val errorType =
            error.javaClass.name
                .replace(safeName, "?")
                .take(MAX_NAME_LENGTH)
        return (listOf(errorType) + frames).joinToString("\n")
    }

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler() ?: return
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                prefs.edit().putString(KEY, summarize(error)).commit()
            } catch (_: Exception) {
                // Preserve Android's normal crash handling if diagnostic storage fails.
            } finally {
                previous.uncaughtException(thread, error)
            }
        }
    }

    fun read(context: Context): String? {
        val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return preferences.getString(KEY, null)
    }
}
