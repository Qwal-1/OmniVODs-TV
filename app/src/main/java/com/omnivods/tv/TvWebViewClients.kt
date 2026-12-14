package com.omnivods.tv

import android.graphics.Bitmap
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class TvWebViewClient(
    private val primaryHost: String,
    private val onPageStartedLoad: () -> Unit,
    private val onPageFinishedLoad: () -> Unit,
    private val onMainFrameError: (String) -> Unit,
    private val onRendererGone: (didCrash: Boolean) -> Unit,
) : WebViewClient() {

    private val allowedHostSuffixes = listOf(
        primaryHost.lowercase(),
        "omnivods.com",
        "youtube.com",
        "youtube-nocookie.com",
        "youtu.be",
        "kick.com",
        "twitch.tv",
        "rumble.com",
        "odysee.com",
        "vimeo.com",
        "facebook.com",
        "linkers.ooo",
        "angelthump.com",
        "destiny.gg",
        "discord.com",
    )

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val uri = request.url ?: return false
        val scheme = uri.scheme?.lowercase() ?: return true
        if (scheme != "http" && scheme != "https") {
            return true
        }
        val host = uri.host?.lowercase() ?: return true
        val allowed = allowedHostSuffixes.any { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
        // Keep allowed origins inside the WebView; block accidental external escapes on TV.
        return !allowed
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
        super.onPageStarted(view, url, favicon)
        onPageStartedLoad()
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        onPageFinishedLoad()
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            val detail = error?.description?.toString()?.takeIf { it.isNotBlank() }
                ?: "Network error while loading ${Uri.parse(BuildConfig.OMNIVODS_URL).host}"
            onMainFrameError(detail)
        }
    }

    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        // Recover gracefully instead of letting Android hard-crash the activity when lmkd kills
        // the WebView renderer under low-RAM pressure on 3 GB TV boxes.
        onRendererGone(detail?.didCrash() == true)
        return true
    }
}

class TvWebChromeClient(
    private val fullscreenContainer: FrameLayout,
    private val onFullscreenChanged: (Boolean) -> Unit,
) : WebChromeClient() {

    private var customView: View? = null
    private var customViewCallback: CustomViewCallback? = null

    val isInFullscreen: Boolean
        get() = customView != null

    override fun getDefaultVideoPoster(): Bitmap {
        // Prevent Android WebView from showing its blown-up grey default play icon while videos load.
        return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view == null) return
        if (customView != null) {
            callback?.onCustomViewHidden()
            return
        }
        customView = view
        customViewCallback = callback
        fullscreenContainer.removeAllViews()
        fullscreenContainer.addView(
            view,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        fullscreenContainer.visibility = View.VISIBLE
        onFullscreenChanged(true)
    }

    override fun onHideCustomView() {
        exitFullscreen()
    }

    fun exitFullscreen(): Boolean {
        if (customView == null) return false
        fullscreenContainer.visibility = View.GONE
        fullscreenContainer.removeAllViews()
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        onFullscreenChanged(false)
        return true
    }
}
