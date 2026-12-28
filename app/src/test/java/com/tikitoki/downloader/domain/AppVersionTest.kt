package com.tikitoki.downloader.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVersionTest {
    @Test
    fun readsOnlyRealVersionPages() {
        val releases = AppVersion.RELEASES
        assertEquals("0.6.1", AppVersion.fromRedirect("$releases/tag/v0.6.1"))
        assertNull(AppVersion.fromRedirect("$releases/tag/v_0.5.5"))
        assertNull(AppVersion.fromRedirect(releases))
        assertNull(AppVersion.fromRedirect("https://example.com/a/b/releases/tag/v9.9.9"))
        assertNull(AppVersion.fromRedirect(null))
    }

    @Test
    fun comparesNumbersNotText() {
        assertTrue(AppVersion.isNewer("0.10.0", "0.9.9"))
        assertTrue(AppVersion.isNewer("0.6.1", "0.6.0-debug"))
        assertFalse(AppVersion.isNewer("0.6.1", "0.6.1"))
        assertFalse(AppVersion.isNewer("0.5.5", "0.6.1"))
        assertFalse(AppVersion.isNewer("0.6.1", ""))
    }

    @Test
    fun choosesTheApkOfThePhone() {
        val phone = AppVersion.apkUrl("0.6.1", listOf("arm64-v8a", "armeabi-v7a"))
        assertEquals("${AppVersion.RELEASES}/download/v0.6.1/app-arm64-v8a-release.apk", phone)
        assertTrue(AppVersion.apkUrl("0.6.1", listOf("armeabi-v7a")).orEmpty().contains("armeabi-v7a"))
        assertNull(AppVersion.apkUrl("0.6.1", listOf("x86_64")))
    }
}
