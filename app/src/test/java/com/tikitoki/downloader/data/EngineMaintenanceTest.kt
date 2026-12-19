package com.tikitoki.downloader.data

import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineMaintenanceTest {
    @Test fun firstLaunchAndDailyRefresh() {
        val day = TimeUnit.DAYS.toMillis(1)
        assertTrue(ExtractorUpdateWorker.updateDue(0, 1))
        assertFalse(ExtractorUpdateWorker.updateDue(1, day))
        assertTrue(ExtractorUpdateWorker.updateDue(1, day + 1))
        assertTrue(ExtractorUpdateWorker.updateDue(day, 1))
    }

    @Test fun separateTracksCanBeCombined() {
        val json = JSONObject("""{"formats":[{"vcodec":"avc1","acodec":"none"},{"acodec":"opus","vcodec":"none"}]}""")
        assertEquals(AvailableTracks(true, true), availableTracks(json))
    }

    @Test fun audioAloneDoesNotOfferVideo() {
        val json = JSONObject("""{"formats":[{"vcodec":"avc1","has_drm":true},{"acodec":"opus"}]}""")
        assertEquals(AvailableTracks(false, true), availableTracks(json))
        assertEquals(AvailableTracks(false, false), availableTracks(JSONObject()))
    }
}
