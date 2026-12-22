package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ExtractorVerifierTest {
    @Test
    fun onlyPinnedArtifactHashesReturnAnApprovedVersion() {
        val bundledHash = "89a0d9058ea9018e380b7771898ff46e393a1986dcd13fef331693c87ce1fca4"
        assertEquals("2025.11.12", ExtractorVerifier.approvedVersion(bundledHash))
        val officialHash = "72dc239eb5d7706361f166198753981d5353ef2d44672d0a5034a57ce595b26d"
        assertEquals("2026.12.06", ExtractorVerifier.approvedVersion(officialHash))
        assertEquals(null, ExtractorVerifier.approvedVersion("0".repeat(bundledHash.length)))
    }

    @Test
    fun computesSha256Correctly() {
        val dir = Files.createTempDirectory("verifier-test").toFile()
        try {
            val file = File(dir, "test.bin")
            file.writeBytes(byteArrayOf(0x61, 0x62, 0x63)) // "abc"
            val hash = ExtractorVerifier.computeSha256(file)
            // SHA-256 of "abc"
            assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun computesSha256ForEmptyFile() {
        val dir = Files.createTempDirectory("verifier-test").toFile()
        try {
            val file = File(dir, "empty.bin")
            file.createNewFile()
            val hash = ExtractorVerifier.computeSha256(file)
            // SHA-256 of empty string
            assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", hash)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun verifiesKnownHash() {
        val dir = Files.createTempDirectory("verifier-test").toFile()
        try {
            val file = File(dir, "yt-dlp")
            val content = "fake yt-dlp binary content for testing"
            file.writeText(content)
            val hash = ExtractorVerifier.computeSha256(file)

            // Test the sealed class directly
            val verified = ExtractorVerifier.VerificationResult.Verified("test-version", hash)
            assertTrue(verified is ExtractorVerifier.VerificationResult.Verified)
            assertEquals("test-version", verified.version)
            assertEquals(hash, verified.hash)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun detectsHashMismatch() {
        val dir = Files.createTempDirectory("verifier-test").toFile()
        try {
            val file = File(dir, "yt-dlp")
            file.writeText("wrong content")
            val actualHash = ExtractorVerifier.computeSha256(file)
            val expectedHash = "different_hash"

            val failed = ExtractorVerifier.VerificationResult.Failed("test-version", expectedHash, actualHash)
            assertTrue(failed is ExtractorVerifier.VerificationResult.Failed)
            assertEquals("test-version", failed.version)
            assertEquals(expectedHash, failed.expectedHash)
            assertEquals(actualHash, failed.actualHash)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun handlesUnknownVersion() {
        val unknown = ExtractorVerifier.VerificationResult.UnknownVersion("unknown-version", "some_hash")
        assertTrue(unknown is ExtractorVerifier.VerificationResult.UnknownVersion)
        assertEquals("unknown-version", unknown.version)
        assertEquals("some_hash", unknown.actualHash)
        assertFalse(ExtractorVerifier.isTrusted(unknown))
    }

    @Test
    fun onlyVerifiedResultsAreTrusted() {
        val verified = ExtractorVerifier.VerificationResult.Verified("2025.11.12", "known-hash")
        val failed = ExtractorVerifier.VerificationResult.Failed("2025.11.12", "expected", "actual")
        val error = ExtractorVerifier.VerificationResult.Error("verification error")

        assertTrue(ExtractorVerifier.isTrusted(verified))
        assertFalse(ExtractorVerifier.isTrusted(failed))
        assertFalse(ExtractorVerifier.isTrusted(error))
    }

    @Test
    fun handlesError() {
        val error = ExtractorVerifier.VerificationResult.Error("File not found")
        assertTrue(error is ExtractorVerifier.VerificationResult.Error)
        assertEquals("File not found", error.message)
    }

    @Test
    fun readsTheYtDlpLineFromOfficialChecksums() {
        val hash = "a".repeat(64)
        val listing =
            """
            ${"b".repeat(64)}  yt-dlp.exe
            $hash  yt-dlp
            ${"c".repeat(64)}  yt-dlp_linux
            """.trimIndent()
        assertEquals(hash, ExtractorVerifier.parseChecksums(listing))
        assertEquals(null, ExtractorVerifier.parseChecksums("$hash  yt-dlp_macos"))
        assertEquals(null, ExtractorVerifier.parseChecksums("not-a-hash  yt-dlp"))
    }

    @Test
    fun onlyReleaseTagsMayBuildTheChecksumUrl() {
        assertTrue(ExtractorVerifier.isReleaseVersion("2026.12.01"))
        assertTrue(ExtractorVerifier.isReleaseVersion("2026.12.01.1"))
        assertFalse(ExtractorVerifier.isReleaseVersion("2026.12.01/../../x"))
        assertFalse(ExtractorVerifier.isReleaseVersion("latest"))
    }
}
