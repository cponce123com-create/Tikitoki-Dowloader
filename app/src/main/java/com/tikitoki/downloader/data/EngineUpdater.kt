package com.tikitoki.downloader.data

import android.content.Context
import com.tikitoki.downloader.domain.AnalysisFailureClassifier
import com.tikitoki.downloader.domain.AnalysisFailureKind
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

internal enum class EngineUpdate { UPDATED, CURRENT, BUSY }

/** When the engine has to be checked. Pure rules, so they can be tested without a phone. */
internal object EngineFreshness {
    private const val STALE_DAYS = 3L
    private const val RETRY_MINUTES = 10L
    private const val MAX_CAUSES = 6

    /** Never checked or too old: update before reading a link instead of failing with an old engine. */
    fun mustUpdateFirst(
        lastSuccess: Long,
        lastAttempt: Long,
        now: Long,
    ): Boolean {
        val stale = lastSuccess <= 0L || now < lastSuccess || now - lastSuccess >= TimeUnit.DAYS.toMillis(STALE_DAYS)
        return stale && attemptAllowed(lastAttempt, now)
    }

    /** Avoids asking GitHub again for every failed item of a long list. */
    fun attemptAllowed(
        lastAttempt: Long,
        now: Long,
    ): Boolean {
        val waited = now - lastAttempt
        return lastAttempt <= 0L || waited < 0L || waited >= TimeUnit.MINUTES.toMillis(RETRY_MINUTES)
    }

    /** A newer engine cannot fix a lost connection, a rate limit or a cancelled download. */
    fun mayFix(error: Throwable): Boolean {
        val cancelled = generateSequence(error) { it.cause }.take(MAX_CAUSES).any { it is YoutubeDL.CanceledException }
        val kind = AnalysisFailureClassifier.classify(error)
        return !cancelled && kind != AnalysisFailureKind.NETWORK && kind != AnalysisFailureKind.RATE_LIMIT
    }
}

/** Keeps yt-dlp current without asking the user: before the first use, every day and after a failure. */
internal object EngineUpdater {
    const val PREFS = "extractor_status"
    private const val LAST_ATTEMPT = "last_attempt"
    private const val LAST_SUCCESS = "last_success"
    private const val HEAL_WAIT_SECONDS = 20L
    private const val MAX_ERROR = 120
    private val installs = AtomicInteger()

    /** Changes each time a new engine is installed in this process. */
    val generation: Int get() = installs.get()

    fun needsUpdateFirst(context: Context): Boolean {
        val prefs = prefs(context)
        return EngineFreshness.mustUpdateFirst(
            prefs.getLong(LAST_SUCCESS, 0L),
            prefs.getLong(LAST_ATTEMPT, 0L),
            System.currentTimeMillis(),
        )
    }

    /** Best effort: when the update is not possible, the installed engine is still tried. */
    fun ensureFresh(context: Context) {
        if (needsUpdateFirst(context)) tryRefresh(context, 0L)
    }

    /** True when a newer engine is available after a failure that started with [before]. */
    fun healedSince(
        context: Context,
        before: Int,
    ): Boolean {
        val allowed =
            EngineFreshness.attemptAllowed(prefs(context).getLong(LAST_ATTEMPT, 0L), System.currentTimeMillis())
        if (generation == before && allowed) tryRefresh(context, HEAL_WAIT_SECONDS)
        return generation != before
    }

    /**
     * Installs the newest stable release when its hash differs from the installed engine.
     * The file is checked before it replaces the current one and before it is ever executed.
     */
    @Synchronized
    fun refresh(
        context: Context,
        waitSeconds: Long = 0L,
    ): EngineUpdate {
        val app = context.applicationContext
        prefs(app).edit().putLong(LAST_ATTEMPT, System.currentTimeMillis()).apply()
        ExtractorAccess.useEngine { YoutubeDL.getInstance().init(app) }
        val binary = ExtractorRecovery.binary(app)
        val expected = EngineRelease.latestHash()
        val result =
            if (EngineRelease.sha256(binary) == expected) {
                EngineUpdate.CURRENT
            } else {
                replace(app, binary, expected, waitSeconds)
            }
        if (result != EngineUpdate.BUSY) recordSuccess(app, result)
        return result
    }

    fun recordFailure(
        context: Context,
        error: Exception,
    ) {
        DiagnosticHistory.record(context, error.message)
        prefs(context).edit().putString("last_result", "Falló: ${error.message.orEmpty().take(MAX_ERROR)}").apply()
    }

    @Suppress("TooGenericExceptionCaught")
    private fun tryRefresh(
        context: Context,
        waitSeconds: Long,
    ) {
        try {
            refresh(context, waitSeconds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: RestoreFailedException) {
            ExtractorAccess.setRecoveryReady(false)
            recordFailure(context, e)
        } catch (e: Exception) {
            recordFailure(context, e)
        }
    }

    private fun replace(
        app: Context,
        binary: File,
        expected: String,
        waitSeconds: Long,
    ): EngineUpdate {
        val candidate = File.createTempFile("yt-dlp-update-", ".tmp", app.cacheDir)
        try {
            EngineRelease.download(candidate)
            if (EngineRelease.sha256(candidate) != expected) {
                throw SecurityException("El motor descargado no coincide con el publicado por yt-dlp")
            }
            val installed = ExtractorAccess.tryUpdateEngine(waitSeconds) { install(app, binary, candidate) }
            if (installed) installs.incrementAndGet()
            return if (installed) EngineUpdate.UPDATED else EngineUpdate.BUSY
        } finally {
            candidate.delete()
        }
    }

    /** Journaled: a crash or a failed check restores the previous engine. */
    private fun install(
        app: Context,
        binary: File,
        candidate: File,
    ) {
        ExtractorRecovery.snapshot(app)
        ExtractorRollback.run(binary, restoreMetadata = { ExtractorRecovery.restoreMetadata(app) }) {
            candidate.copyTo(binary, overwrite = true)
            val engine = YoutubeDL.getInstance()
            checkNotNull(ExtractorVersion.read(app)) { "El motor nuevo no arranca en este teléfono" }
            val smoke = engine.execute(YoutubeDLRequest(emptyList()).addOption("--list-extractors"))
            check(extractorSmokePassed(smoke.exitCode, smoke.out)) { "El motor nuevo no pasó la prueba" }
        }
    }

    private fun recordSuccess(
        app: Context,
        result: EngineUpdate,
    ) {
        prefs(app)
            .edit()
            .putLong(LAST_SUCCESS, System.currentTimeMillis())
            .putString("last_result", "Actualización ejecutada: $result")
            .apply()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Runs [block] and, if an outdated engine may be the cause, updates it and tries once more. */
@Suppress("TooGenericExceptionCaught")
internal suspend fun <T> withEngineHealing(
    context: Context,
    stillWanted: () -> Boolean,
    block: suspend () -> T,
): T {
    val before = EngineUpdater.generation
    return try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val healed =
            if (stillWanted() && EngineFreshness.mayFix(e)) {
                withContext(Dispatchers.IO) { EngineUpdater.healedSince(context, before) }
            } else {
                false
            }
        if (healed && stillWanted()) block() else throw e
    }
}
