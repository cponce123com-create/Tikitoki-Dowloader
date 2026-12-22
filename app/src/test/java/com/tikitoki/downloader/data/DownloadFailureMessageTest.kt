package com.tikitoki.downloader.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DownloadFailureMessageTest {
    @Test
    fun explainsCommonFailuresWithoutExposingExtractorOutput() {
        assertEquals(
            "El formato elegido ya no está disponible. Analiza el enlace y elige otro formato.",
            downloadFailureMessage("ERROR: Requested format is not available"),
        )
        assertEquals(
            "El sitio rechazó el acceso o pide iniciar sesión. Comprueba que el contenido sea accesible.",
            downloadFailureMessage("Sign in to confirm you're not a bot"),
        )
        assertEquals(
            "El motor no pudo procesar el video de YouTube. Revisa las actualizaciones del extractor.",
            downloadFailureMessage("WARNING: No supported JavaScript runtime could be found"),
        )
        val message = downloadFailureMessage("Unknown error https://example.com/private?token=secret")
        assertFalse(message.contains("secret"))
        assertFalse(message.contains("example.com"))
    }
}
