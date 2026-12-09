package com.tikitoki.downloader.data

private val sizeUnit = Regex("(?i)\\b(?:kB|MB|GB|TB)\\b")

/** Sizes remain optional: never infer a file size from a bitrate or quality label. */
internal fun splitFormatLabel(label: String): Pair<String, String?> {
    val separator = label.lastIndexOf(" · ")
    if (separator < 0) return label to null
    val suffix = label.substring(separator + 3)
    if (!sizeUnit.containsMatchIn(suffix) && suffix != "tamaño no disponible") return label to null
    return label.substring(0, separator) to suffix
}
