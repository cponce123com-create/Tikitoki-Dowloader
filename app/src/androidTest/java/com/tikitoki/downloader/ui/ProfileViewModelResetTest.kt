package com.tikitoki.downloader.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileViewModelResetTest {
    @Test
    fun invalidLinkCancelsAndClearsThePreviousAnalysis() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        InstrumentationRegistry
            .getInstrumentation()
            .runOnMainSync {
                val viewModel = ProfileViewModel(application)
                val previous = "https://www.youtube.com/watch?v=ab--cdefghi"
                viewModel.inspect(previous)
                assertTrue(viewModel.isCurrentLink(previous))

                viewModel.inspect("not-a-link")
                assertFalse(viewModel.isCurrentLink(previous))
                val state = viewModel.state.value
                assertFalse(state.loading)
                assertTrue(state.videos.isEmpty())
                assertNotNull(state.error)
                viewModel.reset()
            }
    }
}
