package com.tikitoki.downloader.data

import java.util.Locale

/** Display fixed explanations instead of exposing extractor output, links or private data. */
internal fun downloadFailureMessage(error: String?): String {
    val detail = error.orEmpty().lowercase(Locale.ROOT)

    fun containsAny(vararg terms: String): Boolean = terms.any(detail::contains)

    return when {
        containsAny("429", "too many requests", "limitó temporalmente") ->
            "El sitio limitó las solicitudes. Espera unos minutos y reintenta."
        containsAny("requested format is not available", "formato solicitado") ->
            "El formato elegido ya no está disponible. Analiza el enlace y elige otro formato."
        containsAny("sign in", "login", "autenticación", "no es público", "403", "401") ->
            "El sitio rechazó el acceso o pide iniciar sesión. Comprueba que el contenido sea accesible."
        containsAny("no space", "espacio", "enospc") ->
            "No hay espacio suficiente para guardar el archivo. Libera espacio y reintenta."
        containsAny("no supported javascript runtime", "challenge solving failed") ->
            "El motor no pudo procesar el video de YouTube. Revisa las actualizaciones del extractor."
        containsAny("ffmpeg", "postprocess", "post-process") ->
            "Falló la conversión o unión del archivo. Prueba otro formato y vuelve a intentar."
        containsAny("timeout", "timed out", "connection", "network") ->
            "La conexión falló o tardó demasiado. Comprueba tu red y reintenta."
        containsAny("extract", "extractor", "youtube") ->
            "No se pudo obtener el contenido del sitio. El extractor puede necesitar una actualización."
        else -> "No se pudo completar la descarga. Reintenta o prueba otro formato."
    }
}
