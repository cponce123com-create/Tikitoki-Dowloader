package com.tikitoki.downloader.data

import com.tikitoki.downloader.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadMessagesTest {
    @Test
    fun aFailureSaysItsRealCause() {
        assertEquals(R.string.failure_no_space, failureReason("write failed: ENOSPC (No space left on device)"))
        assertEquals(R.string.failure_gone, failureReason("ERROR: [youtube] abc: Video unavailable"))
        assertEquals(R.string.analysis_error_access, failureReason("HTTP Error 403: Forbidden"))
        assertEquals(R.string.analysis_error_rate_limit, failureReason("HTTP Error 429"))
        assertEquals(R.string.analysis_error_network, failureReason("The read operation timed out"))
        assertEquals(R.string.failure_unknown, failureReason(null))
        assertNull(failureReason("Android necesita permiso para guardar en Descargas."))
    }

    @Test
    fun theSummaryOmitsZeros() {
        assertEquals("5 descargadas", batchSummary(BatchSummary("a", 5, 5, 0, 0, 0)))
        assertEquals("3 descargadas · 1 con error · 2 repetidas", batchSummary(BatchSummary("a", 4, 3, 1, 0, 2)))
    }
}
