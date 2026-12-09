package com.tikitoki.downloader.data

import com.yausername.youtubedl_android.mapper.VideoFormat

/** Some extractors omit vcodec for audio-only streams instead of returning "none". */
internal fun VideoFormat.isKnownAudioOnly(): Boolean =
    !formatId.isNullOrBlank() &&
        !acodec.isNullOrBlank() &&
        acodec != "none" &&
        (vcodec.isNullOrBlank() || vcodec == "none")
