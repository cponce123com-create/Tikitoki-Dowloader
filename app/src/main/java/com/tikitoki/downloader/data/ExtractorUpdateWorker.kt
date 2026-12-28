package com.tikitoki.downloader.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/** Validates an offline extractor listing without relying on network content. */
internal fun extractorSmokePassed(
    exitCode: Int,
    output: String,
): Boolean = exitCode == 0 && output.lineSequence().any { it.trim().equals("youtube", ignoreCase = true) }

/** Updates the Python extractor off the scan/download critical path. */
class ExtractorUpdateWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            try {
                val prefs = applicationContext.getSharedPreferences(EngineUpdater.PREFS, Context.MODE_PRIVATE)
                val manual = inputData.getBoolean("manual", false)
                // Only the daily job: when the app is open it shows the notice itself.
                if ("manual" !in inputData.keyValueMap) AppUpdater.notifyOnce(applicationContext)
                if (!manual && !updateDue(prefs.getLong("last_success", 0L), System.currentTimeMillis())) {
                    return@withContext Result.success()
                }
                // Only live readers hold the lock. Queued or paused items must not block maintenance.
                when (EngineUpdater.refresh(applicationContext)) {
                    EngineUpdate.BUSY -> Result.retry()
                    EngineUpdate.UPDATED, EngineUpdate.CURRENT -> Result.success()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                EngineUpdater.recordFailure(applicationContext, e)
                Result.failure()
            } catch (e: RestoreFailedException) {
                ExtractorAccess.setRecoveryReady(false)
                EngineUpdater.recordFailure(applicationContext, e)
                Result.retry()
            } catch (e: Exception) {
                EngineUpdater.recordFailure(applicationContext, e)
                Result.retry()
            }
        }

    companion object {
        private const val WORK = "tikitoki_extractor_update"

        internal fun updateDue(
            last: Long,
            now: Long,
        ): Boolean = last <= 0L || now < last || now - last >= TimeUnit.HOURS.toMillis(24)

        fun updateNow(
            context: Context,
            manual: Boolean = true,
        ) {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                "tikitoki_extractor_update_now",
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<ExtractorUpdateWorker>()
                    .setInputData(androidx.work.workDataOf("manual" to manual))
                    .setConstraints(
                        Constraints
                            .Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    ).build(),
            )
        }

        fun schedule(context: Context) {
            updateNow(context, manual = false)
            val request =
                PeriodicWorkRequestBuilder<ExtractorUpdateWorker>(24, TimeUnit.HOURS)
                    .setInitialDelay(24, TimeUnit.HOURS)
                    .setConstraints(
                        Constraints
                            .Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build(),
                    ).build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
