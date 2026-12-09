package com.tikitoki.downloader.data

import com.tikitoki.downloader.domain.MediaLinkParser
import com.tikitoki.downloader.domain.MediaPlatform

/** Use the actual source in errors; the download worker serves several platforms. */
internal fun downloadPlatformName(url: String?): String =
    when (url?.let(MediaLinkParser::parse)?.platform) {
        MediaPlatform.YOUTUBE -> "YouTube"
        MediaPlatform.FACEBOOK -> "Facebook"
        MediaPlatform.INSTAGRAM -> "Instagram"
        MediaPlatform.TIKTOK -> "TikTok"
        else -> "El sitio"
    }
