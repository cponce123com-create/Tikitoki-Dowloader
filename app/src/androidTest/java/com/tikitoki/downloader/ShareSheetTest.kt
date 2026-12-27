package com.tikitoki.downloader

import android.content.Intent
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tikitoki.downloader.data.FormatChoice
import com.tikitoki.downloader.data.VideoEntry
import com.tikitoki.downloader.ui.ShareStage
import com.tikitoki.downloader.ui.ShareUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShareSheetTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun videoAndMusicWorkBeforeTheLinkIsRead() {
        val taps = mutableListOf<Boolean>()
        compose.setContent {
            ShareSheetContent(ShareUiState(ShareStage.READING), "TikTok", null, { taps += it }, {}, {})
        }
        compose.onNodeWithText("Video").performClick()
        compose.onNodeWithText("Música").performClick()
        compose.runOnIdle { assertEquals(listOf(false, true), taps) }
    }

    @Test
    fun aQualityDownloadsWithOneTap() {
        val choice = FormatChoice("b720", "HD (720p) · 12 MB", height = 720)
        val entry = VideoEntry("1", "https://www.tiktok.com/@a/video/1", "Un gato")
        var chosen: FormatChoice? = null
        compose.setContent {
            val state = ShareUiState(ShareStage.READY, entry, listOf(choice))
            ShareSheetContent(state, "TikTok", null, {}, { chosen = it }, {})
        }
        compose.onNodeWithText("Un gato").assertExists()
        compose.onNodeWithText("HD (720p)").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(choice, chosen) }
    }

    @Test
    fun sharedTextOpensTheFloatingWindow() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val share = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(context.packageName)
        val target = context.packageManager.queryIntentActivities(share, 0).single()
        assertEquals(ShareActivity::class.java.name, target.activityInfo.name)
    }
}
