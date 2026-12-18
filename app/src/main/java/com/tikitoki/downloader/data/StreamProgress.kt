package com.tikitoki.downloader.data

/**
 * Turns yt-dlp's per-stream percentages into one overall value that never goes backwards.
 *
 * A video + audio download reports 0–100 % for the video and then 0–100 % again for the
 * audio. yt-dlp announces how many streams it chose ("Downloading 1 format(s): 137+140")
 * and starts each one with a "Destination:" line, which is enough to weight them.
 */
internal class StreamProgress {
    private var streams = 1
    private var current = -1
    private var reported = 0

    /** Returns the overall percentage for a progress line, or null for any other line. */
    fun update(line: String): Int? {
        val chosen = FORMATS.find(line)
        if (chosen != null) streams = streamCount(chosen.groupValues[1])
        // A stream kept from an interrupted run is announced without a Destination line.
        val kept = ALREADY_DOWNLOADED.containsMatchIn(line)
        val starts = DESTINATION.containsMatchIn(line)
        if (kept || starts) advance()
        val percent = if (kept) FULL else DownloadProgressParser.percent(line)
        return if (chosen == null && !starts) percent?.let(::overall) else null
    }

    private fun streamCount(spec: String): Int = spec.split('+').size.coerceIn(1, MAX_STREAMS)

    private fun advance() {
        current = (current + 1).coerceAtMost(streams - 1)
    }

    private fun overall(percent: Int): Int {
        val index = current.coerceIn(0, streams - 1)
        val value = ((index * FULL + percent) / streams).coerceIn(0, FULL)
        if (value > reported) reported = value
        return reported
    }

    private companion object {
        const val FULL = 100
        const val MAX_STREAMS = 4
        val FORMATS = Regex("""Downloading \d+ format\(s\): (\S+)""")
        val DESTINATION = Regex("""^\[download\] Destination: """)
        val ALREADY_DOWNLOADED = Regex("""^\[download\] .+ has already been downloaded""")
    }
}
