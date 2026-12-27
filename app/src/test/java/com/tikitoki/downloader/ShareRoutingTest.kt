package com.tikitoki.downloader

import com.tikitoki.downloader.domain.IncomingLinkValidator
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareRoutingTest {
    @Test
    fun singleVideosUseTheFloatingWindowAndListsTheFullApp() {
        val expected =
            mapOf(
                "https://vm.tiktok.com/ZM123/" to false,
                "https://www.tiktok.com/@gato/video/123" to false,
                "https://youtu.be/abcdefghijk" to false,
                "https://www.instagram.com/reel/abc/" to false,
                "https://www.tiktok.com/@gato" to true,
                "https://www.youtube.com/playlist?list=PL1" to true,
                "https://www.facebook.com/photo/?fbid=1" to true,
            )
        expected.forEach { (url, fullApp) ->
            assertEquals(url, fullApp, opensFullApp(checkNotNull(IncomingLinkValidator.validate(url))))
        }
    }
}
