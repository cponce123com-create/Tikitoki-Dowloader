package com.tikitoki.downloader

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.tikitoki.downloader.data.DiagnosticHistory
import com.tikitoki.downloader.data.DownloadSelection
import com.tikitoki.downloader.data.ExtractorUpdateWorker
import com.tikitoki.downloader.data.QuickLink
import com.tikitoki.downloader.data.TikTokVideoSource
import com.tikitoki.downloader.data.VideoThumbnailResolver
import com.tikitoki.downloader.data.rethrowIfFatal
import com.tikitoki.downloader.domain.FacebookPhotoLinks
import com.tikitoki.downloader.domain.IncomingIntentReader
import com.tikitoki.downloader.domain.IncomingLinkValidator
import com.tikitoki.downloader.domain.MediaLink
import com.tikitoki.downloader.domain.Mp3Preset
import com.tikitoki.downloader.ui.ShareViewModel
import com.tikitoki.downloader.ui.TechBackground
import kotlinx.coroutines.launch

/** Profiles, playlists and photo albums need the full app; a single video does not. */
internal fun opensFullApp(link: MediaLink): Boolean = link.collection || FacebookPhotoLinks.isPhotoOnly(link.url)

/**
 * Floating window shown on top of the app that shared the link. One tap queues the download and
 * the window closes, so the user never leaves TikTok, YouTube or Facebook.
 */
class ShareActivity : ComponentActivity() {
    private val model: ShareViewModel by viewModels()
    private var pending: DownloadSelection? = null

    private val permission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val selection = pending
            pending = null
            // Notifications are optional; the storage permission of Android 8 and 9 is not.
            if (granted || Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                selection?.let(::enqueue)
            } else {
                toast(R.string.share_storage_needed)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val link = IncomingLinkValidator.validate(IncomingIntentReader.read(intent))
        when {
            link == null -> {
                toast(R.string.media_invalid_link)
                finish()
            }

            opensFullApp(link) -> {
                openFullApp(link)
            }

            else -> {
                ExtractorUpdateWorker.schedule(applicationContext)
                model.load(link)
                setContent { MaterialTheme(colorScheme = TikitokiColors) { Window(link) } }
            }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Suppress("ktlint:standard:function-naming")
    @Composable
    private fun Window(link: MediaLink) {
        val state by model.state.collectAsState()
        val resolver = remember { VideoThumbnailResolver(applicationContext) }
        val settings = remember { getSharedPreferences("tikitoki_settings", MODE_PRIVATE) }
        ModalBottomSheet(
            onDismissRequest = { finish() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = TechBackground,
        ) {
            ShareSheetContent(
                state = state,
                platform = QuickLink.platformName(link.platform),
                resolver = resolver,
                onQuick = { audio ->
                    val format = if (audio) Mp3Preset.DEFAULT_ID else TikTokVideoSource.DEFAULT_FORMAT
                    download(DownloadSelection(state.entry ?: QuickLink.entry(link), format))
                },
                onChoice = { choice -> state.entry?.let { download(DownloadSelection(it, choice.id)) } },
                onRetry = { model.retry(link) },
            )
        }
        FirstRunNotice(settings)
    }

    private fun download(selection: DownloadSelection) {
        val needed =
            when {
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> Manifest.permission.POST_NOTIFICATIONS
                Build.VERSION.SDK_INT <= Build.VERSION_CODES.P -> Manifest.permission.WRITE_EXTERNAL_STORAGE
                else -> null
            }
        val missing =
            needed != null && ContextCompat.checkSelfPermission(this, needed) != PackageManager.PERMISSION_GRANTED
        if (needed != null && missing) {
            pending = selection
            permission.launch(needed)
        } else {
            enqueue(selection)
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private fun enqueue(selection: DownloadSelection) {
        lifecycleScope.launch {
            try {
                val added = model.enqueue(selection).added > 0
                toast(if (added) R.string.share_queued else R.string.share_duplicate)
                finish()
            } catch (e: Exception) {
                rethrowIfFatal(e)
                DiagnosticHistory.record(applicationContext, e.message)
                toast(R.string.share_queue_failed)
            }
        }
    }

    private fun openFullApp(link: MediaLink) {
        // Built from scratch: nothing from the external intent except the validated link is forwarded.
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, link.url)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        finish()
    }

    private fun toast(message: Int) = Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()
}
