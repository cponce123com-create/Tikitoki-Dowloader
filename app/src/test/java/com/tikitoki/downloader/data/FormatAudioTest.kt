package com.tikitoki.downloader.data

import com.yausername.youtubedl_android.mapper.VideoFormat
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatAudioTest {
    @Test
    fun acceptsAudioWithoutVideoCodecButRejectsMissingAudioAndMuxedVideo() {
        assertTrue(format("140", "aac", null).isKnownAudioOnly())
        assertTrue(format("140", "aac", "none").isKnownAudioOnly())
        assertFalse(format("140", "none", null).isKnownAudioOnly())
        assertFalse(format("140", "aac", "h264").isKnownAudioOnly())
        assertFalse(format("", "aac", null).isKnownAudioOnly())
    }

    private fun format(
        id: String,
        audio: String,
        video: String?,
    ): VideoFormat =
        VideoFormat().apply {
            for ((name, value) in listOf("formatId" to id, "acodec" to audio, "vcodec" to video)) {
                javaClass.getDeclaredField(name).apply { isAccessible = true }.set(this, value)
            }
        }
}
