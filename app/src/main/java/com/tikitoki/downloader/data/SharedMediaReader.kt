package com.tikitoki.downloader.data

import android.content.Context
import com.tikitoki.downloader.domain.DownloadInputPolicy
import com.tikitoki.downloader.domain.MediaLink
import com.tikitoki.downloader.domain.MediaPlatform
import com.tikitoki.downloader.domain.MetadataSanitizer
import com.tikitoki.downloader.domain.ThumbnailUrls
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class SharedMedia(
    val entry: VideoEntry,
    val choices: List<FormatChoice>,
)

/** Reads the title and the qualities of one shared link with a single engine call. */
internal class SharedMediaReader(
    context: Context,
) {
    private val app = context.applicationContext

    suspend fun read(link: MediaLink): SharedMedia =
        withContext(Dispatchers.IO) {
            val info =
                ExtractorAccess.useEngine {
                    YoutubeDL.getInstance().init(app)
                    FFmpeg.getInstance().init(app)
                    YoutubeDL.getInstance().getInfo(engineRequest(app, link.url))
                }
            val id = checkNotNull(info.id?.takeIf { it.isNotBlank() }) { "El enlace no contiene un video." }
            val page =
                DownloadInputPolicy.extractorPage(link.platform, id, info.webpageUrl, link.url, link.collection)
                    ?: link.url
            SharedMedia(
                VideoEntry(
                    id = queueId(link, id),
                    url = page,
                    title = MetadataSanitizer.title(info.title ?: "Video $id"),
                    thumbnail =
                        info.thumbnail?.takeIf { it.startsWith("https://") } ?: ThumbnailUrls.youtube(id, page),
                    durationSeconds = info.duration,
                ),
                CompactDownloadFormats.options(app, info, info.duration),
            )
        }
}

/** Identity of a video in the queue; TikTok keeps the bare ID used since the first version. */
internal fun queueId(
    link: MediaLink,
    id: String,
): String {
    val host =
        java.net
            .URI(link.url)
            .host
            .orEmpty()
    val ownHost = host == "xvideos.com" || host.endsWith(".xvideos.com")
    return when {
        link.platform == MediaPlatform.TIKTOK -> id
        link.platform == MediaPlatform.DIRECT_MEDIA && !ownHost -> "${link.platform.name.lowercase()}:$host:$id"
        else -> "${link.platform.name.lowercase()}:$id"
    }
}
