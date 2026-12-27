package com.tikitoki.downloader.data

import android.content.Context
import com.tikitoki.downloader.domain.DownloadInputPolicy
import com.tikitoki.downloader.domain.IncomingLinkValidator
import com.tikitoki.downloader.domain.MediaLink
import com.tikitoki.downloader.domain.MediaPlatform
import com.tikitoki.downloader.domain.MetadataSanitizer
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Lets a shared link enter the queue before its title is known, so choosing "Video" or "Música"
 * never waits for the analysis. yt-dlp reports the real title while it downloads.
 */
internal object QuickLink {
    private const val PREFIX = "link-"
    private const val ID_BYTES = 10
    private const val MAX_INFO_BYTES = 8L * 1024 * 1024

    fun entry(link: MediaLink): VideoEntry {
        val digest = MessageDigest.getInstance("SHA-256").digest(link.url.toByteArray())
        val id = PREFIX + digest.take(ID_BYTES).joinToString("") { "%02x".format(it) }
        return VideoEntry(id = id, url = link.url, title = "Video de ${platformName(link.platform)}")
    }

    fun isProvisional(videoId: String): Boolean = videoId.startsWith(PREFIX)

    fun platformName(platform: MediaPlatform): String =
        when (platform) {
            MediaPlatform.TIKTOK -> "TikTok"
            MediaPlatform.YOUTUBE -> "YouTube"
            MediaPlatform.FACEBOOK -> "Facebook"
            MediaPlatform.INSTAGRAM -> "Instagram"
            MediaPlatform.DIRECT_MEDIA -> "internet"
        }

    /** Completes a provisional record with the metadata that yt-dlp saved next to [media]. */
    fun describe(
        item: DownloadRecord,
        media: File,
    ): DownloadRecord {
        val stem = media.name.removeSuffix(".${media.extension}").removeSuffix(".original")
        val info = File(media.parentFile, "$stem.info.json")
        val readable = isProvisional(item.videoId) && info.isFile && info.length() in 1..MAX_INFO_BYTES
        val json = if (readable) runCatching { JSONObject(info.readText()) }.getOrNull() else null
        return if (json == null) item else describe(item, json)
    }

    internal fun describe(
        item: DownloadRecord,
        json: JSONObject,
    ): DownloadRecord {
        val title = json.optString("title").takeIf { it.isNotBlank() && it != "null" }
        val page = IncomingLinkValidator.validate(json.optString("webpage_url"))
        val samePlatform = page != null && page.platform == IncomingLinkValidator.validate(item.videoUrl)?.platform
        return item.copy(
            title = if (title == null) item.title else MetadataSanitizer.title(title),
            thumbnail = item.thumbnail ?: thumbnailFromInfo(json),
            videoUrl = if (page != null && samePlatform) page.url else item.videoUrl,
        )
    }
}

/**
 * Request with a private yt-dlp cache. YouTube makes the engine solve a slow JavaScript challenge;
 * the cached player is reused between reading the formats and downloading.
 */
internal fun engineRequest(
    context: Context,
    url: String,
): YoutubeDLRequest =
    YoutubeDLRequest(DownloadInputPolicy.canonicalUrl(url))
        .addOption("--no-playlist")
        .addOption("--cache-dir", File(context.cacheDir, "yt-dlp-cache").absolutePath)
