package com.tikitoki.downloader.data

import java.util.Locale

/** Display fixed explanations instead of exposing extractor output, links or private data. */
internal fun downloadFailureMessage(error: String?): String {
    val detail = error.orEmpty().lowercase(Locale.ROOT)
    return when {
        "429" in detail || "too many requests" in detail || "limitó temporalmente" in detail ->
            "El sitio limitó las solicitudes. Espera unos minutos y reintenta."
        "requested format is not available" in detail || "formato solicitado" in detail ->
            "El formato elegido ya no está disponible. Analiza el enlace y elige otro formato."
        "sign in" in detail || "login" in detail || "autenticación" in detail || "no es público" in detail ||
            "403" in detail || "401" in detail ->
            "El sitio rechazó el acceso o pide iniciar sesión. Comprueba que el contenido sea accesible."
        "no space" in detail || "espacio" in detail || "enospc" in detail ->
            "No hay espacio suficiente para guardar el archivo. Libera espacio y reintenta."
        "no supported javascript runtime" in detail || "challenge solving failed" in detail ->
            "El motor no pudo procesar el video de YouTube. Revisa las actualizaciones del extractor."
        "ffmpeg" in detail || "postprocess" in detail || "post-process" in detail ->
            "Falló la conversión o unión del archivo. Prueba otro formato y vuelve a intentar."
        "timeout" in detail || "timed out" in detail || "connection" in detail || "network" in detail ->
            "La conexión falló o tardó demasiado. Comprueba tu red y reintenta."
        "extract" in detail || "extractor" in detail || "youtube" in detail ->
            "No se pudo obtener el contenido del sitio. El extractor puede necesitar una actualización."
        else -> "No se pudo completar la descarga. Reintenta o prueba otro formato."
    }
}
