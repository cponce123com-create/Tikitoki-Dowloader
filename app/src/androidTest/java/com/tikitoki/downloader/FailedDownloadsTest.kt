package com.tikitoki.downloader

import android.app.Notification
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tikitoki.downloader.data.AppRelease
import com.tikitoki.downloader.data.CompletionNotifier
import com.tikitoki.downloader.data.DownloadRecord
import com.tikitoki.downloader.data.DownloadState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FailedDownloadsTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val record =
        DownloadRecord("1", "https://www.tiktok.com/@a/video/1", "Un gato", null, "best", DownloadState.FAILED)

    @Test
    fun aFailedDownloadShowsItsCauseAndCanBeRetried() {
        val taps = mutableListOf<String>()
        compose.setContent {
            FailedDownloadCard(record.copy(error = "HTTP Error 429"), { taps += "retry" }, { taps += "remove" })
        }
        compose.onNodeWithText("Un gato").assertExists()
        compose.onNodeWithText(context.getString(R.string.analysis_error_rate_limit)).assertExists()
        compose.onNodeWithText("Reintentar").performClick()
        compose.onNodeWithText("Quitar").performClick()
        compose.runOnIdle { assertEquals(listOf("retry", "remove"), taps) }
    }

    @Test
    fun theUpdateDialogOffersDownloadOrLater() {
        val taps = mutableListOf<String>()
        compose.setContent { AppUpdateDialog(AppRelease("9.9.9", ""), { taps += "download" }, { taps += "later" }) }
        compose.onNodeWithText("Baja.pe 9.9.9 está disponible").assertExists()
        compose.onNodeWithText("Descargar").performClick()
        compose.onNodeWithText("Más tarde").performClick()
        compose.runOnIdle { assertEquals(listOf("download", "later"), taps) }
    }

    @Test
    fun aFinishedDownloadCanBeOpenedAndSharedFromItsNotification() {
        val done = record.copy(status = DownloadState.COMPLETED, savedUri = "content://media/external/downloads/1")
        val notice = CompletionNotifier.result(context, done)
        assertEquals("Un gato", notice.extras.getCharSequence(Notification.EXTRA_TITLE).toString())
        assertEquals(listOf("Abrir", "Compartir"), notice.actions.map { it.title.toString() })
        assertTrue(notice.contentIntent != CompletionNotifier.result(context, record).contentIntent)
        // Android 8 and 9 save file:// addresses, which other apps cannot open.
        val legacy = CompletionNotifier.result(context, done.copy(savedUri = "file:///sdcard/a.mp4"))
        assertEquals(0, legacy.actions.orEmpty().size)
    }
}
