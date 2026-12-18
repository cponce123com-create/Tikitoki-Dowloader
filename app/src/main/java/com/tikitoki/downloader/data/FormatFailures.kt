package com.tikitoki.downloader.data

import com.tikitoki.downloader.domain.MetadataSanitizer
import java.util.concurrent.ConcurrentHashMap

/**
 * Last reason why the formats of a video could not be read, kept in memory only so the
 * format sheet can show it instead of a generic "try again".
 */
internal object FormatFailures {
    private val messages = ConcurrentHashMap<String, String>()

    fun record(
        videoId: String,
        message: String?,
    ) {
        val clean = MetadataSanitizer.error(message).ifBlank { "Error sin detalle" }
        messages[videoId] = clean
    }

    fun clear(videoId: String) {
        messages.remove(videoId)
    }

    fun message(videoId: String): String? = messages[videoId]
}
