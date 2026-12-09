package com.tikitoki.downloader.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MediaFileAccessTest {
    @Test
    fun recognizesReadableAndDeletedFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File.createTempFile("baja-media-", ".mp4", context.cacheDir)
        try {
            file.writeText("test")
            assertTrue(canReadMediaFile(context, Uri.fromFile(file)))
            assertTrue(file.delete())
            assertFalse(canReadMediaFile(context, Uri.fromFile(file)))
        } finally {
            file.delete()
        }
    }

    @Test
    fun rejectsUnsupportedUriSchemes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(canReadMediaFile(context, Uri.parse("https://example.com/video.mp4")))
    }
}
