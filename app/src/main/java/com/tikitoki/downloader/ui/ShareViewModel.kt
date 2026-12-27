package com.tikitoki.downloader.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tikitoki.downloader.data.DiagnosticHistory
import com.tikitoki.downloader.data.DownloadQueue
import com.tikitoki.downloader.data.DownloadSelection
import com.tikitoki.downloader.data.EngineUpdater
import com.tikitoki.downloader.data.EnqueueSummary
import com.tikitoki.downloader.data.FormatChoice
import com.tikitoki.downloader.data.SharedMediaReader
import com.tikitoki.downloader.data.VideoEntry
import com.tikitoki.downloader.data.rethrowIfFatal
import com.tikitoki.downloader.data.withEngineHealing
import com.tikitoki.downloader.domain.MediaLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class ShareStage { UPDATING_ENGINE, READING, READY, FAILED }

internal data class ShareUiState(
    val stage: ShareStage = ShareStage.READING,
    val entry: VideoEntry? = null,
    val choices: List<FormatChoice> = emptyList(),
    val error: String? = null,
)

/** Reads one shared link while the floating window already accepts "Video" or "Música". */
internal class ShareViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val reader = SharedMediaReader(application)
    private val mutableState = MutableStateFlow(ShareUiState())
    val state: StateFlow<ShareUiState> = mutableState
    private var job: Job? = null

    fun load(link: MediaLink) {
        if (job == null) read(link)
    }

    fun retry(link: MediaLink) {
        job?.cancel()
        read(link)
    }

    suspend fun enqueue(selection: DownloadSelection): EnqueueSummary =
        DownloadQueue.enqueue(getApplication(), listOf(selection), announce = false)

    @Suppress("TooGenericExceptionCaught")
    private fun read(link: MediaLink) {
        val app = getApplication<Application>()
        job =
            viewModelScope.launch(Dispatchers.IO) {
                try {
                    if (EngineUpdater.needsUpdateFirst(app)) {
                        show(ShareUiState(ShareStage.UPDATING_ENGINE))
                        EngineUpdater.ensureFresh(app)
                    }
                    show(ShareUiState(ShareStage.READING))
                    val media = withEngineHealing(app, { isActive }) { reader.read(link) }
                    show(ShareUiState(ShareStage.READY, media.entry, media.choices))
                } catch (e: Throwable) {
                    rethrowIfFatal(e)
                    DiagnosticHistory.record(app, e.message)
                    val cause = IllegalStateException(e.message, e)
                    show(ShareUiState(ShareStage.FAILED, error = AnalysisErrors.message(app, cause, link.platform)))
                }
            }
    }

    private suspend fun show(next: ShareUiState) = withContext(Dispatchers.Main) { mutableState.value = next }
}
