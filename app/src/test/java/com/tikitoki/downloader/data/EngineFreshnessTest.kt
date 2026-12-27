package com.tikitoki.downloader.data

import com.yausername.youtubedl_android.YoutubeDL
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

class EngineFreshnessTest {
    private val now = TimeUnit.DAYS.toMillis(100)

    @Test
    fun aNewInstallationUpdatesBeforeItsFirstDownload() {
        assertTrue(EngineFreshness.mustUpdateFirst(lastSuccess = 0, lastAttempt = 0, now = now))
    }

    @Test
    fun aRecentEngineDoesNotDelayTheUser() {
        val yesterday = now - TimeUnit.DAYS.toMillis(1)
        assertFalse(EngineFreshness.mustUpdateFirst(yesterday, yesterday, now))
        val lastWeek = now - TimeUnit.DAYS.toMillis(7)
        assertTrue(EngineFreshness.mustUpdateFirst(lastWeek, lastWeek, now))
    }

    @Test
    fun aFailedAttemptIsNotRepeatedImmediately() {
        val minuteAgo = now - TimeUnit.MINUTES.toMillis(1)
        assertFalse(EngineFreshness.mustUpdateFirst(lastSuccess = 0, lastAttempt = minuteAgo, now = now))
        assertFalse(EngineFreshness.attemptAllowed(minuteAgo, now))
        assertTrue(EngineFreshness.attemptAllowed(now - TimeUnit.MINUTES.toMillis(10), now))
    }

    @Test
    fun onlyFailuresOfTheEngineTriggerAnUpdate() {
        assertTrue(EngineFreshness.mayFix(IllegalStateException("Unable to extract webpage video data")))
        assertTrue(EngineFreshness.mayFix(IllegalStateException("HTTP Error 403: Forbidden")))
        assertFalse(EngineFreshness.mayFix(IllegalStateException("HTTP Error 429")))
        assertFalse(EngineFreshness.mayFix(IllegalStateException("x", UnknownHostException("tiktok.com"))))
        assertFalse(EngineFreshness.mayFix(IllegalStateException("x", YoutubeDL.CanceledException())))
    }
}
