package com.tikitoki.downloader.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import java.io.File
import java.io.FileInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException

/**
 * Verifies the integrity of the yt-dlp binary by checking its SHA-256 hash
 * against a known-good value from the official yt-dlp GitHub releases.
 *
 * This mitigates supply-chain attacks where the update channel (youtubedl-android)
 * could be compromised to deliver a malicious binary.
 */
internal object ExtractorVerifier {
    private const val TAG = "ExtractorVerifier"
    private const val ALGORITHM = "SHA-256"
    private const val BUFFER_SIZE = 8192
    private const val TIMEOUT_MS = 20_000
    private const val MAX_LISTING_BYTES = 64 * 1024
    private const val RELEASE_ASSET = "yt-dlp"
    private val RELEASE_VERSION = Regex("""\d{4}\.\d{2}\.\d{2}(?:\.\d{1,3})?""")
    private val SHA256_HEX = Regex("[0-9a-f]{64}")

    /**
     * Known-good SHA-256 hashes for yt-dlp binary versions.
     * Format: version -> lowercase hex SHA-256 of the exact Python archive installed by the app.
     * Source: https://github.com/yt-dlp/yt-dlp/releases
     *
     * These hashes are pinned to the exact binary shipped by the dependency version in the
     * version catalog. Update this map in the same change that upgrades youtubedl-android.
     * An unknown version is rejected; it must never silently become trusted.
     */
    private val KNOWN_HASHES =
        mapOf(
            // youtubedl-android 0.18.1 / library AAR res/raw/ytdlp
            "2025.11.12" to "89a0d9058ea9018e380b7771898ff46e393a1986dcd13fef331693c87ce1fca4",
            // Official yt-dlp 2026.12.06 release asset named yt-dlp.
            "2026.12.06" to "72dc239eb5d7706361f166198753981d5353ef2d44672d0a5034a57ce595b26d",
        )

    /**
     * Computes the SHA-256 hash of a file.
     */
    @Throws(NoSuchAlgorithmException::class)
    internal fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance(ALGORITHM)
        val buffer = ByteArray(BUFFER_SIZE)
        FileInputStream(file).use { input ->
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * Verifies the yt-dlp binary against known-good hashes.
     * Returns a VerificationResult indicating success, failure, or unknown version.
     */
    internal sealed class VerificationResult {
        data class Verified(
            val version: String,
            val hash: String,
        ) : VerificationResult()

        data class Failed(
            val version: String,
            val expectedHash: String,
            val actualHash: String,
        ) : VerificationResult()

        data class UnknownVersion(
            val version: String,
            val actualHash: String,
        ) : VerificationResult()

        data class Error(
            val message: String,
        ) : VerificationResult()
    }

    internal fun isTrusted(result: VerificationResult): Boolean = result is VerificationResult.Verified

    internal fun approvedVersion(hash: String): String? = KNOWN_HASHES.entries.firstOrNull { it.value == hash }?.key

    /**
     * Verifies the currently installed yt-dlp binary.
     * Called after an update to ensure the binary matches official releases.
     *
     * The bundled version is pinned in [KNOWN_HASHES]. A newer version is accepted only when its
     * hash equals the one yt-dlp publishes in the SHA2-256SUMS file of that same official release;
     * anything else is rejected and the previous binary is restored.
     */
    @Suppress("ReturnCount", "TooGenericExceptionCaught")
    internal fun verifyInstalledBinary(
        context: Context,
        officialHash: (String) -> String? = ::officialReleaseHash,
    ): VerificationResult {
        try {
            val binary = ExtractorRecovery.binary(context)
            if (!binary.exists()) {
                return VerificationResult.Error("yt-dlp binary not found at ${binary.absolutePath}")
            }
            val actualHash = computeSha256(binary)
            approvedVersion(actualHash)?.let { return VerificationResult.Verified(it, actualHash) }
            val version =
                ExtractorVersion.read(context)
                    ?: return VerificationResult.Error("Cannot read yt-dlp version")
            val expectedHash =
                KNOWN_HASHES[version]
                    ?: officialHash(version)
                    ?: return VerificationResult.UnknownVersion(version, actualHash)
            return if (expectedHash == actualHash) {
                VerificationResult.Verified(version, actualHash)
            } else {
                VerificationResult.Failed(version, expectedHash, actualHash)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return VerificationResult.Error("Verification failed: ${e.message}")
        }
    }

    /** Release tags look like 2026.12.01 or 2026.12.01.1; nothing else may reach the URL. */
    internal fun isReleaseVersion(version: String): Boolean = RELEASE_VERSION.matches(version)

    /** Reads the hash for [asset] from a `sha256sum` style listing ("<hash>  <name>"). */
    internal fun parseChecksums(
        listing: String,
        asset: String = RELEASE_ASSET,
    ): String? =
        listing
            .lineSequence()
            .map { it.trim().split(Regex("\\s+\\*?"), limit = 2) }
            .firstOrNull { it.size == 2 && it[1] == asset && SHA256_HEX.matches(it[0].lowercase()) }
            ?.get(0)
            ?.lowercase()

    @Suppress("TooGenericExceptionCaught", "SwallowedException")
    private fun officialReleaseHash(version: String): String? {
        if (!isReleaseVersion(version)) return null
        return try {
            val url = URL("https://github.com/yt-dlp/yt-dlp/releases/download/$version/SHA2-256SUMS")
            val connection = url.openConnection() as HttpURLConnection
            try {
                parseChecksums(readListing(connection))
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Cannot read official yt-dlp checksums: ${e.message}")
            null
        }
    }

    private fun readListing(connection: HttpURLConnection): String {
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.instanceFollowRedirects = true
        val ok = connection.responseCode == HttpURLConnection.HTTP_OK && connection.url.protocol == "https"
        if (!ok) return ""
        return connection.inputStream.use { String(it.readUpTo(MAX_LISTING_BYTES), Charsets.UTF_8) }
    }

    /**
     * Verifies and logs the result. Returns true if verified, false otherwise.
     * Logs details for audit trail.
     */
    internal fun verifyAndLog(context: Context): Boolean {
        val result = verifyInstalledBinary(context)
        return when (result) {
            is VerificationResult.Verified -> {
                Log.i(TAG, "✅ yt-dlp verification PASSED: version=${result.version}, hash=${result.hash}")
                true
            }
            is VerificationResult.Failed -> {
                Log.e(
                    TAG,
                    "❌ yt-dlp verification FAILED: version=${result.version}, expected=${result.expectedHash}, actual=${result.actualHash}",
                )
                false
            }
            is VerificationResult.UnknownVersion -> {
                Log.w(
                    TAG,
                    "⚠️ yt-dlp version UNKNOWN (no reference hash): version=${result.version}, hash=${result.actualHash}. " +
                        "No official checksum matched; the update is rejected.",
                )
                // Fail closed: neither the pinned list nor the official release checksums
                // vouch for this binary, so the previous one is restored.
                false
            }
            is VerificationResult.Error -> {
                Log.e(TAG, "❌ yt-dlp verification ERROR: ${result.message}")
                false
            }
        }
    }
}
