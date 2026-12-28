package com.tikitoki.downloader.domain

/** Rules to recognize a newer Baja.pe release. Pure, so they can be tested without a phone. */
internal object AppVersion {
    const val RELEASES = "https://github.com/cponce123com-create/Tikitoki-Dowloader/releases"
    private val TAG_PAGE = Regex("https://github\\.com/[^/?#]+/[^/?#]+/releases/tag/v(\\d{1,4}\\.\\d{1,4}\\.\\d{1,4})")
    private val NUMBERS = Regex("(\\d{1,4})\\.(\\d{1,4})\\.(\\d{1,4})")
    private val PUBLISHED_ABIS = setOf("arm64-v8a", "armeabi-v7a")

    /** GitHub answers "releases/latest" with a redirect to the page of the newest public tag. */
    fun fromRedirect(location: String?): String? = location?.let { TAG_PAGE.matchEntire(it)?.groupValues?.get(1) }

    fun isNewer(
        candidate: String,
        installed: String,
    ): Boolean {
        val new = numbers(candidate)
        val current = numbers(installed)
        val difference = new.zip(current).map { (a, b) -> a.compareTo(b) }.firstOrNull { it != 0 }
        return difference != null && difference > 0
    }

    /** The file for this phone; null when no published APK matches its processor. */
    fun apkUrl(
        version: String,
        abis: List<String>,
    ): String? {
        val abi = abis.firstOrNull { it in PUBLISHED_ABIS }
        return if (abi == null) null else "$RELEASES/download/v$version/app-$abi-release.apk"
    }

    private fun numbers(version: String): List<Int> =
        NUMBERS
            .find(version)
            ?.groupValues
            ?.drop(1)
            ?.map { it.toInt() }
            .orEmpty()
}
