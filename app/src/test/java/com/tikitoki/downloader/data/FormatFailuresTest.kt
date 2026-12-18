package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatFailuresTest {
    @Test
    fun keepsTheLastReasonUntilFormatsLoad() {
        FormatFailures.record("abc", "ERROR: Sign in to confirm you're not a bot")
        assertEquals("ERROR: Sign in to confirm you're not a bot", FormatFailures.message("abc"))
        FormatFailures.clear("abc")
        assertNull(FormatFailures.message("abc"))
    }

    @Test
    fun blankReasonsStillExplainSomething() {
        FormatFailures.record("empty", null)
        assertEquals("Error sin detalle", FormatFailures.message("empty"))
    }
}
