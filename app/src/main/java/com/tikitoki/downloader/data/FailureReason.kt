package com.tikitoki.downloader.data

import android.content.Context
import com.tikitoki.downloader.R
import com.tikitoki.downloader.domain.AnalysisFailureClassifier
import com.tikitoki.downloader.domain.AnalysisFailureKind

/** Messages written by Baja.pe itself already say what to do. */
private val OWN_MESSAGES =
    listOf("Android necesita", "La carpeta", "No se pudo crear", "No se pudo escribir")

private val NO_SPACE = listOf("no space left", "enospc")
private val GONE =
    listOf("http error 404", "video unavailable", "not available", "has been removed", "status code 10204")

/** Explanation for a failed download, or null when [error] can be shown as it is. */
internal fun failureReason(error: String?): Int? {
    val text = error.orEmpty()
    val lower = text.lowercase()
    return when {
        OWN_MESSAGES.any { text.startsWith(it) } -> null
        NO_SPACE.any { it in lower } -> R.string.failure_no_space
        GONE.any { it in lower } -> R.string.failure_gone
        else -> siteReason(AnalysisFailureClassifier.classify(IllegalStateException(text)))
    }
}

private fun siteReason(kind: AnalysisFailureKind): Int =
    when (kind) {
        AnalysisFailureKind.RATE_LIMIT -> R.string.analysis_error_rate_limit
        AnalysisFailureKind.ACCESS -> R.string.analysis_error_access
        AnalysisFailureKind.NETWORK -> R.string.analysis_error_network
        AnalysisFailureKind.EXTRACTOR_RESPONSE, AnalysisFailureKind.UNKNOWN -> R.string.failure_unknown
    }

internal fun failureMessage(
    context: Context,
    error: String?,
): String = failureReason(error)?.let(context::getString) ?: error.orEmpty()
