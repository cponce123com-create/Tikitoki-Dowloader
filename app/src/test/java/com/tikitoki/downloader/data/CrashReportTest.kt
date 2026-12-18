package com.tikitoki.downloader.data

import org.junit.Assert.assertTrue
import org.junit.Test

class CrashReportTest {
    @Test
    fun reportStartsWithVersionAndKeepsTheCause() {
        val error = IllegalStateException("fuera", UnsatisfiedLinkError("libffmpeg.so"))
        val report = CrashReport.report("0.5.4", "Android 34 · Test Phone", "main", error)
        assertTrue(report.startsWith("Baja.pe 0.5.4\n"))
        assertTrue(report.contains("Hilo: main"))
        assertTrue(report.contains("IllegalStateException: fuera"))
        assertTrue(report.contains("UnsatisfiedLinkError: libffmpeg.so"))
    }
}
