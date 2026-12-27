package com.tikitoki.downloader.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Official yt-dlp release files.
 *
 * Uses the "latest/download" links instead of the GitHub API: the API allows few anonymous
 * requests per public IP address, and mobile carriers put many phones behind the same one.
 */
internal object EngineRelease {
    private const val LATEST = "https://github.com/yt-dlp/yt-dlp/releases/latest/download"
    private const val ASSET = "yt-dlp"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 20_000
    private const val MAX_LISTING_BYTES = 64 * 1024
    private const val MAX_BINARY_BYTES = 32L * 1024 * 1024
    private val SEPARATOR = Regex("\\s+\\*?")
    private val SHA256_HEX = Regex("[0-9a-f]{64}")

    /** SHA-256 that yt-dlp publishes for the newest stable engine. */
    fun latestHash(): String {
        val listing =
            open("$LATEST/SHA2-256SUMS") { input -> String(input.readUpTo(MAX_LISTING_BYTES), Charsets.UTF_8) }
        return parseChecksums(listing) ?: throw IOException("La lista de verificación del motor no es válida")
    }

    /** Downloads the newest engine to [target]. The caller must check its hash before using it. */
    fun download(target: File) {
        open("$LATEST/$ASSET") { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                var read = input.read(buffer)
                while (read >= 0) {
                    total += read
                    if (total > MAX_BINARY_BYTES) throw IOException("El motor descargado es demasiado grande")
                    output.write(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
        }
    }

    /** Reads the hash for the engine from a `sha256sum` style listing ("<hash>  <name>"). */
    fun parseChecksums(listing: String): String? =
        listing
            .lineSequence()
            .map { it.trim().split(SEPARATOR, limit = 2) }
            .firstOrNull { it.size == 2 && it[1] == ASSET && SHA256_HEX.matches(it[0].lowercase()) }
            ?.first()
            ?.lowercase()

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var read = input.read(buffer)
            while (read >= 0) {
                digest.update(buffer, 0, read)
                read = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun <T> open(
        address: String,
        read: (InputStream) -> T,
    ): T {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        try {
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK || connection.url.protocol != "https") {
                throw IOException("GitHub respondió $code al buscar el motor")
            }
            return connection.inputStream.use(read)
        } finally {
            connection.disconnect()
        }
    }
}
