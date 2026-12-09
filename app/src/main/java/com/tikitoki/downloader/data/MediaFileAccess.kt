package com.tikitoki.downloader.data

import android.content.Context
import android.net.Uri
import java.io.IOException

/** Check access without deleting the library entry when a provider or file is unavailable. */
internal fun canReadMediaFile(context: Context, uri: Uri): Boolean {
    if (uri.scheme !in setOf("content", "file")) return false
    return try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (_: SecurityException) {
        false
    } catch (_: IOException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }
}

internal class MediaFileUnavailableException : IOException()
