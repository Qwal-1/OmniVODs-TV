package com.omnivods.tv

import java.net.URI

/**
 * Limits in-app updates to APKs attached to OmniVODs-TV releases. The JS bridge is reachable from
 * embedded third-party frames, so the URL it receives cannot be trusted.
 */
internal object UpdateUrlPolicy {

    // Both the tag and the file name must start with a letter or digit, which rules out "..".
    private val releaseApk = Regex(
        "https://github\\.com/Qwal-1/OmniVODs-TV/releases/download/" +
            "[a-z0-9][a-z0-9._-]*/[a-z0-9][a-z0-9._-]*\\.apk",
        RegexOption.IGNORE_CASE,
    )

    fun isReleaseApk(url: String): Boolean = releaseApk.matches(url)

    /** GitHub serves release files by redirecting to a signed githubusercontent.com URL. */
    fun isAllowedRedirect(url: String): Boolean {
        if (isReleaseApk(url)) return true
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase() ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.userInfo == null &&
            host.endsWith(".githubusercontent.com")
    }
}
