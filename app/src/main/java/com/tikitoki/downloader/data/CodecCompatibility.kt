package com.tikitoki.downloader.data

import android.media.MediaCodecList
import java.util.Locale

/** Video codec families as yt-dlp and the Android decoders name them. */
internal enum class VideoCodecFamily(
    val label: String,
    val androidMime: String?,
) {
    H264("H.264", "video/avc"),
    HEVC("H.265", "video/hevc"),
    VP9("VP9", "video/x-vnd.on2.vp9"),
    AV1("AV1", "video/av01"),
    OTHER("otro", null),
    UNKNOWN("", null),
}

/**
 * Keeps downloads playable on ordinary phones, galleries and messaging apps.
 *
 * yt-dlp ranks VP9 and H.265 above H.264 and Opus above AAC. Those files download
 * correctly but many devices and apps cannot decode them, so the default mode asks
 * for H.264 video with AAC audio and only falls back to other codecs when needed.
 */
internal object CodecCompatibility {
    /** yt-dlp format sort: best codec no better than H.264, then resolution, then AAC audio. */
    const val COMPATIBLE_SORT = "vcodec:h264,res,acodec:aac"

    fun family(vcodec: String?): VideoCodecFamily {
        val value = vcodec?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            value.isEmpty() || value == "none" -> VideoCodecFamily.UNKNOWN
            value.startsWith("avc") || value.startsWith("h264") -> VideoCodecFamily.H264
            HEVC_PREFIXES.any(value::startsWith) -> VideoCodecFamily.HEVC
            value.startsWith("vp9") || value.startsWith("vp09") -> VideoCodecFamily.VP9
            value.startsWith("av01") || value.startsWith("av1") -> VideoCodecFamily.AV1
            else -> VideoCodecFamily.OTHER
        }
    }

    /**
     * Higher is better. H.264 always wins; another codec the device can decode comes next;
     * an unknown codec is neutral; a codec without a decoder on this device comes last.
     */
    fun score(
        vcodec: String?,
        decodes: (VideoCodecFamily) -> Boolean,
    ): Int {
        val family = family(vcodec)
        return when {
            family == VideoCodecFamily.H264 -> SCORE_H264
            family == VideoCodecFamily.UNKNOWN -> SCORE_UNKNOWN
            decodes(family) -> SCORE_DECODABLE
            else -> SCORE_UNSUPPORTED
        }
    }

    /** Separate video streams get AAC audio first; Opus only when the site offers nothing else. */
    fun mergeAudioSelector(videoId: String): String = "$videoId+bestaudio[ext=m4a]/$videoId+bestaudio"

    /** Batch preset that keeps the requested height ceiling while preferring AAC audio. */
    fun heightSelector(height: Int): String =
        "bestvideo[height<=$height]+bestaudio[ext=m4a]/bestvideo[height<=$height]+bestaudio/best[height<=$height]"

    /**
     * Strict H.264 selector for the automatic compatibility retry. Built internally and passed
     * as a single process argument, never through the persisted format field.
     */
    fun strictSelector(heightCeiling: Int?): String {
        val cap = heightCeiling?.let { "[height<=$it]" }.orEmpty()
        val h264 = "[vcodec~='^(avc|h264)']"
        return "bv*$h264$cap+ba[ext=m4a]/b$h264$cap/bv*$h264$cap+ba"
    }

    fun heightCeiling(formatId: String): Int? {
        val match = HEIGHT_CEILING.find(formatId) ?: return null
        return match.groupValues[1].toIntOrNull()
    }

    private val HEVC_PREFIXES = listOf("hev", "hvc", "h265", "bytevc1")
    private val HEIGHT_CEILING = Regex("height<=([0-9]{2,5})")
    private const val SCORE_H264 = 3
    private const val SCORE_DECODABLE = 2
    private const val SCORE_UNKNOWN = 1
    private const val SCORE_UNSUPPORTED = 0
}

/** Device decoder lookup, computed once per process. */
internal object DeviceDecoders {
    private val mimes: Set<String> by lazy {
        runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS)
                .codecInfos
                .asSequence()
                .filterNot { it.isEncoder }
                .flatMap { it.supportedTypes.asSequence() }
                .map { it.lowercase(Locale.ROOT) }
                .toSet()
        }.getOrDefault(emptySet())
    }

    fun decodes(mime: String): Boolean = mime.lowercase(Locale.ROOT) in mimes

    fun decodes(family: VideoCodecFamily): Boolean {
        val mime = family.androidMime
        return family == VideoCodecFamily.H264 || (mime != null && decodes(mime))
    }
}
