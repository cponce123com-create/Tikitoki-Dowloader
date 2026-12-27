package com.tikitoki.downloader.data

import android.content.Context
import com.tikitoki.downloader.R
import com.tikitoki.downloader.domain.Mp3Preset
import com.yausername.youtubedl_android.YoutubeDL
import org.json.JSONObject

/** Queries real streams without loading the reflective VideoInfo mapper. */
internal fun basicFormats(
    context: Context,
    url: String,
): List<FormatChoice> {
    val request = engineRequest(context, url).addOption("--dump-single-json")
    val response = ExtractorAccess.useEngine { YoutubeDL.getInstance().execute(request) }
    check(response.exitCode == 0) { "No se pudieron consultar las pistas." }
    val tracks = availableTracks(JSONObject(response.out))
    return buildList {
        if (tracks.video && tracks.audio) {
            add(FormatChoice(TikTokVideoSource.DEFAULT_FORMAT, context.getString(R.string.format_video_best)))
        }
        if (tracks.audio) {
            add(FormatChoice(Mp3Preset.DEFAULT_ID, context.getString(R.string.format_audio_mp3), isAudio = true))
        }
    }
}

internal data class AvailableTracks(
    val video: Boolean,
    val audio: Boolean,
)

internal fun availableTracks(info: JSONObject): AvailableTracks {
    val list = info.optJSONArray("formats")
    val formats =
        (0 until (list?.length() ?: 0))
            .mapNotNull { list?.optJSONObject(it) }
            .filterNot { it.optBoolean("has_drm") }
    val missing = setOf("", "none", "null")
    return AvailableTracks(
        video = formats.any { it.optString("vcodec") !in missing },
        audio = formats.any { it.optString("acodec") !in missing },
    )
}
