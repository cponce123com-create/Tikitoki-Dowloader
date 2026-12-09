package com.tikitoki.downloader.ui

import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.tikitoki.downloader.data.UniversalMediaSource
import com.tikitoki.downloader.data.VideoEntry
import com.tikitoki.downloader.data.VideoThumbnailResolver
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RockolaScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val context by lazy { InstrumentationRegistry.getInstrumentation().targetContext }

    @Before
    fun clearRockolaPreferences() {
        context
            .getSharedPreferences("rockola", 0)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun tabsAreVisibleAndListsCanOpenAnEmptyFavoriteList() {
        compose.setContent {
            MaterialTheme {
                RockolaScreen(
                    source = UniversalMediaSource(context),
                    thumbnailResolver = VideoThumbnailResolver(context),
                    onDownload = {},
                    onOpenYouTube = {},
                    searchOverride = { _, _ -> emptyList() },
                )
            }
        }

        compose.onNodeWithText("Rockola").assertIsDisplayed()
        compose.onNodeWithText("Explorar").assertIsDisplayed()
        compose.onNodeWithText("En cola · 0").assertIsDisplayed()
        compose.onNodeWithText("Mis listas").performClick()
        compose.onNodeWithText("Favoritos").performClick()
        compose.onNodeWithText("Todavía no hay videos en esta lista.").assertIsDisplayed()
    }

    @Test
    fun searchDisplaysResultsInCompactLayout() {
        val queries = mutableListOf<String>()
        compose.setContent {
            MaterialTheme {
                RockolaScreen(
                    source = UniversalMediaSource(context),
                    thumbnailResolver = VideoThumbnailResolver(context),
                    onDownload = {},
                    onOpenYouTube = {},
                    modifier = Modifier.height(500.dp),
                    searchOverride = { text, _ ->
                        queries.add(text)
                        if (text == "Carlos Vives") {
                            listOf(VideoEntry("youtube:Geqmpq0tjNU", "https://youtu.be/Geqmpq0tjNU", "Canción de prueba", null))
                        } else {
                            emptyList()
                        }
                    },
                )
            }
        }

        compose.onNodeWithText("Canción, artista o enlace").performTextInput("Carlos Vives")
        compose.onNodeWithContentDescription("Buscar en YouTube").performClick()
        compose.waitUntil(timeoutMillis = 15_000) { queries.contains("Carlos Vives") }
        compose.onNodeWithText("Canción de prueba").assertExists()
        assertEquals("Carlos Vives", queries.last())
    }

    @Test
    fun searchFailureShowsRetryWithoutClosingScreen() {
        compose.setContent {
            MaterialTheme {
                RockolaScreen(
                    source = UniversalMediaSource(context),
                    thumbnailResolver = VideoThumbnailResolver(context),
                    onDownload = {},
                    onOpenYouTube = {},
                    searchOverride = { _, _ -> throw IllegalStateException("network unavailable") },
                )
            }
        }
        compose.onNodeWithText("Canción, artista o enlace").performTextInput("Salsa")
        compose.onNodeWithContentDescription("Buscar en YouTube").performClick()
        compose.onNodeWithText("No se pudo consultar YouTube. Comprueba tu conexión.").assertExists()
        compose.onNodeWithText("Reintentar").assertExists()
    }
}
