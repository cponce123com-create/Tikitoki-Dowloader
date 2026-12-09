package com.tikitoki.downloader.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashSummaryTest {
    @Test
    fun summaryContainsCodeLocationButNotExceptionMessage() {
        val error = IllegalStateException("https://example.com/private?token=secret")
        error.stackTrace =
            arrayOf(StackTraceElement("com.tikitoki.downloader.ui.RockolaScreen", "search", "RockolaScreen.kt", 42))
        val summary = CrashSummary.summarize(error)
        assertTrue(summary.contains("IllegalStateException"))
        assertTrue(summary.contains("RockolaScreen.search:42"))
        assertFalse(summary.contains("secret"))
        assertFalse(summary.contains("example.com"))
    }
}
