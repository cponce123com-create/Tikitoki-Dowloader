package com.tikitoki.downloader.data

import com.tikitoki.downloader.domain.DownloadInputPolicy
import com.yausername.youtubedl_android.mapper.VideoFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CodecCompatibilityTest {
    @Test
    fun recognizesCodecNamesFromYouTubeAndTikTok() {
        assertEquals(VideoCodecFamily.H264, CodecCompatibility.family("avc1.640028"))
        assertEquals(VideoCodecFamily.H264, CodecCompatibility.family("h264"))
        assertEquals(VideoCodecFamily.HEVC, CodecCompatibility.family("h265"))
        assertEquals(VideoCodecFamily.HEVC, CodecCompatibility.family("bytevc1"))
        assertEquals(VideoCodecFamily.HEVC, CodecCompatibility.family("hvc1.1.6.L120.90"))
        assertEquals(VideoCodecFamily.VP9, CodecCompatibility.family("vp09.00.40.08"))
        assertEquals(VideoCodecFamily.VP9, CodecCompatibility.family("vp9"))
        assertEquals(VideoCodecFamily.AV1, CodecCompatibility.family("av01.0.08M.08"))
        assertEquals(VideoCodecFamily.UNKNOWN, CodecCompatibility.family(null))
        assertEquals(VideoCodecFamily.UNKNOWN, CodecCompatibility.family("none"))
    }

    @Test
    fun ranksH264AboveDecodableAboveUnsupported() {
        val noDecoders: (VideoCodecFamily) -> Boolean = { false }
        val allDecoders: (VideoCodecFamily) -> Boolean = { true }
        val h264 = CodecCompatibility.score("avc1", noDecoders)
        assertTrue(h264 > CodecCompatibility.score("av01", allDecoders))
        assertTrue(CodecCompatibility.score("av01", allDecoders) > CodecCompatibility.score(null, noDecoders))
        assertTrue(CodecCompatibility.score(null, noDecoders) > CodecCompatibility.score("av01", noDecoders))
    }

    @Test
    fun generatedSelectorsPassTheQueueInputPolicy() {
        val merge = CodecCompatibility.mergeAudioSelector("137")
        assertEquals("137+bestaudio[ext=m4a]/137+bestaudio", merge)
        assertEquals(merge, DownloadInputPolicy.safeFormatId(merge))
        val batch = CodecCompatibility.heightSelector(720)
        assertEquals(batch, DownloadInputPolicy.safeFormatId(batch))
        assertTrue(batch.startsWith("bestvideo[height<=720]+bestaudio[ext=m4a]/"))
        assertEquals(720, CodecCompatibility.heightCeiling(batch))
        assertNull(CodecCompatibility.heightCeiling("137+bestaudio[ext=m4a]/137+bestaudio"))
    }

    @Test
    fun strictSelectorKeepsTheHeightCeilingAndOnlyAcceptsH264() {
        val capped = CodecCompatibility.strictSelector(1080)
        assertTrue(capped.contains("[height<=1080]"))
        assertTrue(capped.contains("[vcodec~='^(avc|h264)']"))
        assertTrue(capped.contains("+ba[ext=m4a]"))
        assertTrue(!CodecCompatibility.strictSelector(null).contains("height"))
    }

    @Test
    fun compactPickerPrefersPlayableH264OverAnyOtherMp4() {
        val formats =
            listOf(
                video("av1", 1280, 720, "mp4", "av01.0.05M.08"),
                video("h264", 1280, 720, "webm", "avc1.4d401f"),
                video("hevc", 1920, 1080, "mp4", "hvc1"),
                video("vp9", 1920, 1080, "webm", "vp09.00.40.08"),
                audio("aac"),
            )
        val noDecoders = CompactDownloadFormats.videoTracks(formats) { false }
        assertEquals("h264", noDecoders[720]?.formatId)
        val onlyVp9 = CompactDownloadFormats.videoTracks(formats) { it == VideoCodecFamily.VP9 }
        assertEquals("vp9", onlyVp9[1080]?.formatId)
    }

    private fun video(
        id: String,
        width: Int,
        height: Int,
        ext: String,
        vcodec: String,
    ) = format(
        "formatId" to id,
        "width" to width,
        "height" to height,
        "ext" to ext,
        "acodec" to "none",
        "vcodec" to vcodec,
    )

    private fun audio(id: String) =
        format(
            "formatId" to id,
            "ext" to "m4a",
            "acodec" to "aac",
            "vcodec" to "none",
            "abr" to 128,
        )

    private fun format(vararg values: Pair<String, Any>): VideoFormat =
        VideoFormat().apply {
            for ((name, value) in values) {
                javaClass.getDeclaredField(name).apply { isAccessible = true }.set(this, value)
            }
        }
}
