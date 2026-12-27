package com.tikitoki.downloader.data

import com.tikitoki.downloader.domain.DownloadIdentity
import com.tikitoki.downloader.domain.IncomingLinkValidator
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickLinkTest {
    private val link = checkNotNull(IncomingLinkValidator.validate("https://vm.tiktok.com/ZM123/"))
    private val entry = QuickLink.entry(link)
    private val record =
        DownloadRecord(DownloadIdentity.key(entry.id, audio = false), entry.url, entry.title, null, "best")

    @Test
    fun theSameLinkAlwaysGetsTheSameSafeId() {
        assertEquals(entry, QuickLink.entry(link))
        val other = checkNotNull(IncomingLinkValidator.validate("https://vm.tiktok.com/ZM124/"))
        assertNotEquals(entry.id, QuickLink.entry(other).id)
        assertTrue(entry.id.all { it.isLetterOrDigit() || it == '-' })
        assertTrue(QuickLink.isProvisional(record.videoId))
        assertFalse(QuickLink.isProvisional("7301234567890123456"))
    }

    @Test
    fun theDownloadCompletesTitleThumbnailAndAccount() {
        val json =
            JSONObject()
                .put("title", "Un gato")
                .put("thumbnail", "https://p16.tiktokcdn.com/a.jpg")
                .put("webpage_url", "https://www.tiktok.com/@gato/video/123")
        val described = QuickLink.describe(record, json)
        assertEquals("Un gato", described.title)
        assertEquals("https://p16.tiktokcdn.com/a.jpg", described.thumbnail)
        assertEquals("https://www.tiktok.com/@gato/video/123", described.videoUrl)
        assertEquals(record.videoId, described.videoId)
    }

    @Test
    fun metadataCannotMoveTheRecordToAnotherSite() {
        val json = JSONObject().put("title", "").put("webpage_url", "https://www.youtube.com/watch?v=abcdefghijk")
        val described = QuickLink.describe(record, json)
        assertEquals(record.videoUrl, described.videoUrl)
        assertEquals(record.title, described.title)
    }
}
