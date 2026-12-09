package com.tikitoki.downloader.data

private val sizeUnit = Regex("(?i)\\b(?:kB|MB|GB|TB)\\b")
private const val LABEL_SEPARATOR = " · "

/** Sizes remain optional: never infer a file size from a bitrate or quality label. */
internal fun splitFormatLabel(label: String): Pair<String, String?> {
    val separator = label.lastIndexOf(LABEL_SEPARATOR)
    val suffix = if (separator >= 0) label.substring(separator + LABEL_SEPARATOR.length) else ""
    return if (separator >= 0 && (sizeUnit.containsMatchIn(suffix) || suffix == "tamaño no disponible")) {
        label.substring(0, separator) to suffix
    } else {
        label to null
    }
}
