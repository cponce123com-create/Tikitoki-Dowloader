package com.tikitoki.downloader

import androidx.annotation.StringRes
import androidx.media3.common.PlaybackException

/** Tells the user why a file did not play instead of one generic message for every cause. */
@StringRes
internal fun playbackErrorMessage(
    error: PlaybackException,
    audioOnly: Boolean,
): Int =
    when (error.errorCode) {
        in DECODER_ERRORS -> if (audioOnly) R.string.playback_error_audio_codec else R.string.playback_error_codec
        in CONTAINER_ERRORS -> R.string.playback_error_corrupt
        in MISSING_FILE_ERRORS -> R.string.playback_error_missing
        else -> R.string.playback_error_generic
    }

private val DECODER_ERRORS =
    setOf(
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
        PlaybackException.ERROR_CODE_DECODER_QUERY_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES,
        PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED,
    )

private val CONTAINER_ERRORS =
    setOf(
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED,
        PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED,
    )

private val MISSING_FILE_ERRORS =
    setOf(
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_NO_PERMISSION,
    )
