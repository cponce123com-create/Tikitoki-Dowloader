package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamProgressTest {
    @Test
    fun weightsVideoAndAudioStreamsWithoutGoingBackwards() {
        val progress = StreamProgress()
        assertNull(progress.update("[info] abc: Downloading 1 format(s): 137+140"))
        assertNull(progress.update("[download] Destination: /cache/abc.f137.mp4"))
        assertEquals(25, progress.update("[download]  50.0% of 10.00MiB at 1.00MiB/s ETA 00:05"))
        assertEquals(50, progress.update("[download] 100% of 10.00MiB in 00:10"))
        assertNull(progress.update("[download] Destination: /cache/abc.f140.m4a"))
        assertEquals(50, progress.update("[download]   0.0% of 2.00MiB at 1.00MiB/s ETA 00:02"))
        assertEquals(100, progress.update("[download] 100% of 2.00MiB in 00:02"))
    }

    @Test
    fun singleStreamKeepsTheReportedPercentage() {
        val progress = StreamProgress()
        progress.update("[info] abc: Downloading 1 format(s): 18")
        progress.update("[download] Destination: /cache/abc.mp4")
        assertEquals(42, progress.update("[download]  42.7% of 10MiB at 1MiB/s ETA 00:06"))
    }

    @Test
    fun countsAStreamKeptFromAnInterruptedRun() {
        val progress = StreamProgress()
        progress.update("[info] abc: Downloading 1 format(s): 137+140")
        assertEquals(50, progress.update("[download] /cache/abc.f137.mp4 has already been downloaded"))
        progress.update("[download] Destination: /cache/abc.f140.m4a")
        assertEquals(75, progress.update("[download]  50.0% of 2.00MiB at 1.00MiB/s ETA 00:01"))
    }
}
