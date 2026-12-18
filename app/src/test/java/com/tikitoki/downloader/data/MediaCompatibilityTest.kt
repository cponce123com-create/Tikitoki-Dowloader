package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaCompatibilityTest {
    private val typicalPhone: (String) -> Boolean = { it in setOf("video/avc", "audio/mp4a-latm", "audio/opus") }

    @Test
    fun acceptsH264WithAac() {
        val tracks = MediaTracks(listOf("video/avc"), listOf("audio/mp4a-latm"))
        assertNull(MediaCompatibility.problem(tracks, "mp4", typicalPhone))
    }

    @Test
    fun flagsVideoWithoutADecoderOnThisPhone() {
        val tracks = MediaTracks(listOf("video/hevc"), listOf("audio/mp4a-latm"))
        val problem = MediaCompatibility.problem(tracks, "mp4", typicalPhone)
        assertEquals(CompatibilityProblem.VIDEO_DECODER_MISSING, problem)
    }

    @Test
    fun flagsOpusAudioInsideMp4EvenWhenThePhoneDecodesIt() {
        val tracks = MediaTracks(listOf("video/avc"), listOf("audio/opus"))
        assertEquals(CompatibilityProblem.OPUS_IN_MP4, MediaCompatibility.problem(tracks, "mp4", typicalPhone))
        assertNull(MediaCompatibility.problem(tracks, "webm", typicalPhone))
    }

    @Test
    fun flagsAudioWithoutADecoder() {
        val tracks = MediaTracks(listOf("video/avc"), listOf("audio/ac3"))
        val problem = MediaCompatibility.problem(tracks, "mp4", typicalPhone)
        assertEquals(CompatibilityProblem.AUDIO_DECODER_MISSING, problem)
    }
}
