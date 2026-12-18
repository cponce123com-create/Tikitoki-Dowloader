package com.tikitoki.downloader.data

import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.util.Locale

/** The track types found in a finished file, as Android names them. */
internal data class MediaTracks(
    val videoMimes: List<String>,
    val audioMimes: List<String>,
)

/** Why a finished file may not play on this phone or in other apps. */
internal enum class CompatibilityProblem(
    val diagnostic: String,
) {
    VIDEO_DECODER_MISSING("Este teléfono no tiene decodificador para el video descargado"),
    AUDIO_DECODER_MISSING("Este teléfono no tiene decodificador para el audio descargado"),
    OPUS_IN_MP4("Audio Opus dentro de MP4: muchas galerías y apps no lo reproducen"),
}

/** Checks a finished download before it is published to the user's library. */
internal object MediaCompatibility {
    /** Pure decision so it can be tested without Android decoders. */
    fun problem(
        tracks: MediaTracks,
        extension: String,
        decodes: (String) -> Boolean,
    ): CompatibilityProblem? {
        val video = tracks.videoMimes.map { it.lowercase(Locale.ROOT) }
        val audio = tracks.audioMimes.map { it.lowercase(Locale.ROOT) }
        val mp4Video = extension.lowercase(Locale.ROOT) in mp4Extensions && video.isNotEmpty()
        return when {
            video.any { !decodes(it) } -> CompatibilityProblem.VIDEO_DECODER_MISSING
            audio.any { !decodes(it) } -> CompatibilityProblem.AUDIO_DECODER_MISSING
            mp4Video && OPUS_MIME in audio -> CompatibilityProblem.OPUS_IN_MP4
            else -> null
        }
    }

    /**
     * Returns null when the file looks playable, or when Android cannot read its header at all;
     * an unreadable header is reported by the player itself rather than blocking the download.
     */
    fun check(file: File): CompatibilityProblem? {
        val tracks = readTracks(file) ?: return null
        return problem(tracks, file.extension, DeviceDecoders::decodes)
    }

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private fun readTracks(file: File): MediaTracks? {
        val extractor = MediaExtractor()
        return try {
            extractor.setDataSource(file.absolutePath)
            val mimes =
                (0 until extractor.trackCount).mapNotNull { index ->
                    extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)
                }
            MediaTracks(
                videoMimes = mimes.filter { it.startsWith("video/") },
                audioMimes = mimes.filter { it.startsWith("audio/") },
            )
        } catch (error: Exception) {
            rethrowIfFatal(error)
            null
        } finally {
            extractor.release()
        }
    }

    private val mp4Extensions = setOf("mp4", "m4v", "mov")
    private const val OPUS_MIME = "audio/opus"
}
