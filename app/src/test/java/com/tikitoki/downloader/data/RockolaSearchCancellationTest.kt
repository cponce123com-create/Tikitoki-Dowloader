package com.tikitoki.downloader.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

class RockolaSearchCancellationTest {
    @Test
    fun cancellationInterruptsBlockingExtractorWork() =
        runBlocking {
            val started = CompletableDeferred<Unit>()
            val interrupted = AtomicBoolean(false)
            val search =
                launch {
                    runCancellableSearch {
                        started.complete(Unit)
                        try {
                            Thread.sleep(60_000)
                        } catch (error: InterruptedException) {
                            interrupted.set(true)
                            throw error
                        }
                    }
                }
            started.await()
            withTimeout(5_000) { search.cancelAndJoin() }
            assertTrue(interrupted.get())
        }
}
