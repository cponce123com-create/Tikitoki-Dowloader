package com.tikitoki.downloader.data

import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublishDownloadTest {
    @Test
    fun recordsPublishedFileWhenWorkerIsCancelled() =
        runTest {
            val events = mutableListOf<String>()
            val job =
                launch {
                    val worker = currentCoroutineContext()[Job]!!
                    publishAndRecordDownload(
                        publish = {
                            events.add("publish")
                            worker.cancel()
                            "file"
                        },
                        record = {
                            yield()
                            events.add("record:$it")
                            true
                        },
                        discard = { events.add("discard:$it") },
                    )
                }
            job.join()
            assertTrue(job.isCancelled)
            assertEquals(listOf("publish", "record:file"), events)
        }

    @Test
    fun discardsFileWhenDownloadWasPausedOrCancelled() =
        runTest {
            val events = mutableListOf<String>()
            val recorded =
                publishAndRecordDownload(
                    publish = { "file" },
                    record = { false },
                    discard = { events.add(it) },
                )
            assertFalse(recorded)
            assertEquals(listOf("file"), events)
        }

    @Test
    fun discardsFileIfRecordingFails() =
        runTest {
            val events = mutableListOf<String>()
            try {
                publishAndRecordDownload(
                    publish = { "file" },
                    record = { throw IllegalStateException("database error") },
                    discard = { events.add(it) },
                )
            } catch (_: IllegalStateException) {
                events.add("error")
            }
            assertEquals(listOf("file", "error"), events)
        }
}
