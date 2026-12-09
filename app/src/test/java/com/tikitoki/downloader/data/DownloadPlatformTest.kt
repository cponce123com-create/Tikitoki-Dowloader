package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadPlatformTest {
    @Test
    fun identifiesTheSourceOfDownloadErrors() {
        assertEquals("YouTube", downloadPlatformName("https://youtu.be/Geqmpq0tjNU?si=dO5PmtkbpQZiib2z"))
        assertEquals("TikTok", downloadPlatformName("https://www.tiktok.com/@user/video/123"))
        assertEquals("El sitio", downloadPlatformName("https://youtube.com.evil.example/watch?v=abc"))
    }
}
