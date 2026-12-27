package com.omnivods.tv

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateUrlPolicyTest {

    private val release = "https://github.com/Qwal-1/OmniVODs-TV/releases/download"

    @Test
    fun acceptsOwnReleaseApks() {
        assertTrue(UpdateUrlPolicy.isReleaseApk("$release/v0.0.7/omnivods-tv.apk"))
        assertTrue(UpdateUrlPolicy.isReleaseApk("https://github.com/qwal-1/omnivods-tv/releases/download/v1.2.3/app.apk"))
    }

    @Test
    fun rejectsEverythingElse() {
        listOf(
            "",
            "https://github.com/someone/else/releases/download/v1/omnivods-tv.apk",
            "https://github.com/Qwal-1/OmniVODs-TV-fork/releases/download/v1/a.apk",
            "$release/../../../../someone/else/releases/download/v1/a.apk",
            "$release/%2e%2e/a.apk",
            "$release/v1/a.apk\n",
            "$release/v1/a.apk?x=1",
            "$release/v1/a.zip",
            "http://github.com/Qwal-1/OmniVODs-TV/releases/download/v1/a.apk",
            "https://github.com@evil.test/Qwal-1/OmniVODs-TV/releases/download/v1/a.apk",
            "https://raw.githubusercontent.com/someone/else/main/a.apk",
            "https://omnivods.com/a.apk",
        ).forEach { assertFalse(it, UpdateUrlPolicy.isReleaseApk(it)) }
    }

    @Test
    fun followsOnlyGitHubDownloadRedirects() {
        assertTrue(UpdateUrlPolicy.isAllowedRedirect("https://release-assets.githubusercontent.com/a/b?sig=x%2By"))
        assertTrue(UpdateUrlPolicy.isAllowedRedirect("$release/v0.0.7/omnivods-tv.apk"))
        listOf(
            "http://release-assets.githubusercontent.com/a",
            "https://githubusercontent.com.evil.test/a",
            "https://release-assets.githubusercontent.com@evil.test/a",
            "https://github.com/someone/else/releases/download/v1/a.apk",
            "/relative",
        ).forEach { assertFalse(it, UpdateUrlPolicy.isAllowedRedirect(it)) }
    }
}
