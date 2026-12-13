package com.omnivods.tv

import android.webkit.CookieManager
import android.webkit.JavascriptInterface

/**
 * Exposed to the web app as `window.OmniVodsTV`.
 */
class TvJsBridge(
    private val onTextInputActiveChanged: (Boolean) -> Unit,
    private val onKeepScreenOnChanged: (Boolean) -> Unit,
    private val onExitRequested: () -> Unit,
    private val onCheckForUpdate: () -> Unit,
    private val onInstallUpdate: (String) -> Unit,
) {
    @JavascriptInterface
    fun setTextInputActive(active: Boolean) {
        onTextInputActiveChanged(active)
    }

    @JavascriptInterface
    fun setKeepScreenOn(on: Boolean) {
        onKeepScreenOnChanged(on)
    }

    @JavascriptInterface
    fun exitApp() {
        onExitRequested()
    }

    @JavascriptInterface
    fun flushCookies() {
        CookieManager.getInstance().flush()
    }

    @JavascriptInterface
    fun getAppVersion(): String = BuildConfig.VERSION_NAME

    @JavascriptInterface
    fun checkForUpdate() {
        onCheckForUpdate()
    }

    @JavascriptInterface
    fun installUpdate(downloadUrl: String) {
        onInstallUpdate(downloadUrl)
    }
}
