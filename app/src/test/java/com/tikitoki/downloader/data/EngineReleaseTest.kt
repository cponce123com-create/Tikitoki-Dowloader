package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files

class EngineReleaseTest {
    @Test
    fun readsTheEngineLineFromOfficialChecksums() {
        val hash = "a".repeat(64)
        val listing = "${"b".repeat(64)}  yt-dlp.exe\n$hash  yt-dlp\n${"c".repeat(64)}  yt-dlp_linux"
        assertEquals(hash, EngineRelease.parseChecksums(listing))
        assertEquals(hash, EngineRelease.parseChecksums("${hash.uppercase()} *yt-dlp"))
        assertNull(EngineRelease.parseChecksums("$hash  yt-dlp_macos"))
        assertNull(EngineRelease.parseChecksums("not-a-hash  yt-dlp"))
    }

    @Test
    fun computesSha256() {
        val file = Files.createTempFile("engine", ".bin").toFile()
        try {
            assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                EngineRelease.sha256(file),
            )
            file.writeText("abc")
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                EngineRelease.sha256(file),
            )
        } finally {
            file.delete()
        }
    }
}
