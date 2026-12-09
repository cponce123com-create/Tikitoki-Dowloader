package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatLabelTest {
    @Test
    fun separatesOnlyReportedSizes() {
        assertEquals("HD (720p)" to "39,0 MB", splitFormatLabel("HD (720p) · 39,0 MB"))
        assertEquals("MP3 · 240K" to null, splitFormatLabel("MP3 · 240K"))
        assertEquals("MP3" to "aprox. 5 MB", splitFormatLabel("MP3 · aprox. 5 MB"))
        assertEquals("Video · MP4" to "tamaño no disponible", splitFormatLabel("Video · MP4 · tamaño no disponible"))
    }
}
