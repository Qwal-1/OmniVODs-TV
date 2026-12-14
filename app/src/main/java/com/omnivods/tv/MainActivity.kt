package com.omnivods.tv

import android.annotation.SuppressLint
import android.content.ComponentCallbacks2
import android.content.Intent
import android.graphics.Color
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import java.util.concurrent.Executors
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

class MainActivity : AppCompatActivity() {

    private lateinit var rootContainer: FrameLayout
    private lateinit var webView: WebView
    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var loadingSpinner: ProgressBar
    private lateinit var errorOverlay: LinearLayout
    private lateinit var errorDetail: TextView
    private lateinit var retryButton: Button
    private lateinit var chromeClient: TvWebChromeClient
    private lateinit var appUpdater: AppUpdater
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var mediaSession: MediaSession? = null
    private var checkedUpdateOnLaunch = false
    private var lastKeepScreenOn: Boolean? = null

    @Volatile
    private var textInputActive = false
    private var hasLoadedOnce = false
    private var lastBackPressMs = 0L
    private var selectLongPressFired = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val selectLongPressRunnable = Runnable {
        selectLongPressFired = true
        webView.evaluateJavascript(
            "window.__omnivodsTvKey && window.__omnivodsTvKey('long_select', false)",
            null,
        )
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        enterImmersiveMode()

        rootContainer = findViewById(R.id.rootContainer)
        webView = findViewById(R.id.webView)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        loadingSpinner = findViewById(R.id.loadingSpinner)
        errorOverlay = findViewById(R.id.errorOverlay)
        errorDetail = findViewById(R.id.errorDetail)
        retryButton = findViewById(R.id.retryButton)

        retryButton.setOnClickListener {
            hideErrorOverlay()
            loadingSpinner.visibility = View.VISIBLE
            webView.loadUrl(BuildConfig.OMNIVODS_URL)
        }

        appUpdater = AppUpdater(this)
        configureWebView()
        setupMediaSession()
        webView.loadUrl(BuildConfig.OMNIVODS_URL)
    }

    private fun setupMediaSession() {
        val session = MediaSession(this, "OmniVODsTV")
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() {
                updateMediaPlaybackState(true)
                dispatchTvKeyToWeb("play")
            }

            override fun onPause() {
                updateMediaPlaybackState(false)
                dispatchTvKeyToWeb("pause")
            }

            override fun onFastForward() {
                dispatchTvKeyToWeb("fast_forward")
            }

            override fun onRewind() {
                dispatchTvKeyToWeb("rewind")
            }

            override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                val keyEvent: KeyEvent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                }
                if (keyEvent != null && keyEvent.action == KeyEvent.ACTION_DOWN) {
                    val action = when (keyEvent.keyCode) {
                        KeyEvent.KEYCODE_HEADSETHOOK,
                        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "play_pause"
                        KeyEvent.KEYCODE_MEDIA_PLAY -> "play"
                        KeyEvent.KEYCODE_MEDIA_PAUSE -> "pause"
                        KeyEvent.KEYCODE_MEDIA_REWIND -> "rewind"
                        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> "fast_forward"
                        else -> null
                    }
                    if (action != null) {
                        dispatchTvKeyToWeb(action)
                        return true
                    }
                }
                return super.onMediaButtonEvent(mediaButtonIntent)
            }
        })
        session.isActive = true
        mediaSession = session
        updateMediaPlaybackState(false)
    }

    private fun updateMediaPlaybackState(isPlaying: Boolean) {
        val state = if (isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val playbackState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_REWIND or
                    PlaybackState.ACTION_FAST_FORWARD
            )
            .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, if (isPlaying) 1.0f else 0f)
            .build()
        mediaSession?.setPlaybackState(playbackState)
    }

    private fun triggerUpdateCheck() {
        appUpdater.checkForUpdate { json ->
            runOnUiThread {
                webView.evaluateJavascript(
                    "window.__omnivodsTvUpdate && window.__omnivodsTvUpdate($json)",
                    null,
                )
            }
        }
    }

    private fun dispatchTvKeyToWeb(action: String, isRepeat: Boolean = false) {
        runOnUiThread {
            webView.evaluateJavascript(
                "window.__omnivodsTvKey && window.__omnivodsTvKey('$action', $isRepeat)",
                null,
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        WebView.setWebContentsDebuggingEnabled(BuildConfig.DEBUG)
        webView.setBackgroundColor(Color.parseColor("#0B0C0E"))
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true

        val settings = webView.settings
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.mediaPlaybackRequiresUserGesture = false
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        // Keep Android's native Chrome WebView UA (not desktop Linux) so hardware HLS decoding
        // (Kick) works cleanly, but strip "; wv" and "Version/4.0" so YouTube embeds aren't
        // throttled as a restricted WebView.
        val cleanAndroidChromeUa = settings.userAgentString
            .replace("; wv)", ")")
            .replace(Regex("Version/\\d+\\.\\d+\\s+"), "")
        settings.userAgentString = "$cleanAndroidChromeUa OmniVODsTV/1.0"

        val cookies = CookieManager.getInstance()
        cookies.setAcceptCookie(true)
        cookies.setAcceptThirdPartyCookies(webView, true)

        // Force YouTube embeds to use H.264 (hardware-decoded via OMX.Nvidia.h264.decode on
        // Shield TV) instead of AV1/VP9 which fall back to laggy CPU software decoding in WebView.
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(
                webView,
                YOUTUBE_FORCE_H264_JS,
                setOf("https://www.youtube.com", "https://www.youtube-nocookie.com"),
            )
        }

        val bridge = TvJsBridge(
            onTextInputActiveChanged = { active ->
                textInputActive = active
            },
            onKeepScreenOnChanged = { keepOn ->
                if (lastKeepScreenOn == keepOn) return@TvJsBridge
                lastKeepScreenOn = keepOn
                runOnUiThread {
                    updateMediaPlaybackState(keepOn)
                    if (keepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }
            },
            onExitRequested = {
                runOnUiThread { handleRootBackExit() }
            },
            onCheckForUpdate = {
                triggerUpdateCheck()
            },
            onInstallUpdate = { url ->
                appUpdater.downloadAndInstall(
                    downloadUrl = url,
                    onProgress = { pct ->
                        runOnUiThread {
                            webView.evaluateJavascript(
                                "window.__omnivodsTvUpdateProgress && window.__omnivodsTvUpdateProgress($pct)",
                                null,
                            )
                        }
                    },
                    onError = { msg ->
                        val escaped = org.json.JSONObject.quote(msg)
                        runOnUiThread {
                            webView.evaluateJavascript(
                                "window.__omnivodsTvUpdateError && window.__omnivodsTvUpdateError($escaped)",
                                null,
                            )
                        }
                    },
                )
            },
        )
        webView.addJavascriptInterface(bridge, "OmniVodsTV")

        val primaryHost = Uri.parse(BuildConfig.OMNIVODS_URL).host ?: "omnivods.com"
        webView.webViewClient = TvWebViewClient(
            primaryHost = primaryHost,
            onPageStartedLoad = {
                if (!hasLoadedOnce) {
                    loadingSpinner.visibility = View.VISIBLE
                }
            },
            onPageFinishedLoad = {
                hasLoadedOnce = true
                loadingSpinner.visibility = View.GONE
                flushCookiesAsync()
                if (!checkedUpdateOnLaunch) {
                    checkedUpdateOnLaunch = true
                    triggerUpdateCheck()
                }
            },
            onMainFrameError = { detail ->
                loadingSpinner.visibility = View.GONE
                showErrorOverlay(detail)
            },
            onRendererGone = { didCrash ->
                runOnUiThread { recoverFromRendererGone(didCrash) }
            },
        )

        chromeClient = TvWebChromeClient(
            fullscreenContainer = fullscreenContainer,
            onFullscreenChanged = { enterImmersiveMode() },
        )
        webView.webChromeClient = chromeClient
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // When the native error overlay is visible, let Android handle D-pad focus on Retry.
        if (errorOverlay.visibility == View.VISIBLE) {
            return super.dispatchKeyEvent(event)
        }

        // Let the Android TV on-screen keyboard / IME work normally when typing in Search.
        if (textInputActive && event.keyCode != KeyEvent.KEYCODE_BACK) {
            return super.dispatchKeyEvent(event)
        }

        val actionName = mapKeyCodeToTvAction(event.keyCode) ?: return super.dispatchKeyEvent(event)

        // Support short-tap ("select") vs 450ms hold ("long_select") on OK/Center/Enter.
        // Uses a timer instead of KeyEvent.repeatCount because many TV remotes (e.g. Shield)
        // don't emit repeat events for DPAD_CENTER.
        if (actionName == "select") {
            if (event.action == KeyEvent.ACTION_DOWN) {
                if (event.repeatCount == 0) {
                    selectLongPressFired = false
                    mainHandler.removeCallbacks(selectLongPressRunnable)
                    mainHandler.postDelayed(selectLongPressRunnable, 450L)
                }
                return true
            }
            if (event.action == KeyEvent.ACTION_UP) {
                mainHandler.removeCallbacks(selectLongPressRunnable)
                if (!selectLongPressFired) {
                    webView.evaluateJavascript(
                        "window.__omnivodsTvKey && window.__omnivodsTvKey('select', false)",
                        null,
                    )
                }
                selectLongPressFired = false
                return true
            }
            return super.dispatchKeyEvent(event)
        }

        if (event.action == KeyEvent.ACTION_DOWN) {
            if (actionName == "back" && chromeClient.isInFullscreen) {
                chromeClient.exitFullscreen()
                return true
            }
            if (actionName == "back" && textInputActive) {
                textInputActive = false
                webView.evaluateJavascript("document.activeElement?.blur?.()", null)
                return super.dispatchKeyEvent(event)
            }
            val isRepeat = event.repeatCount > 0
            webView.evaluateJavascript(
                "window.__omnivodsTvKey && window.__omnivodsTvKey('$actionName', $isRepeat)",
                null,
            )
            return true
        }

        // Consume ACTION_UP for intercepted remote keys so WebView doesn't also scroll/click.
        if (event.action == KeyEvent.ACTION_UP) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun mapKeyCodeToTvAction(keyCode: Int): String? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_UP -> "up"
        KeyEvent.KEYCODE_DPAD_DOWN -> "down"
        KeyEvent.KEYCODE_DPAD_LEFT -> "left"
        KeyEvent.KEYCODE_DPAD_RIGHT -> "right"
        KeyEvent.KEYCODE_DPAD_CENTER,
        KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER -> "select"
        KeyEvent.KEYCODE_BACK -> "back"
        KeyEvent.KEYCODE_HEADSETHOOK,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "play_pause"
        KeyEvent.KEYCODE_MEDIA_PLAY -> "play"
        KeyEvent.KEYCODE_MEDIA_PAUSE -> "pause"
        KeyEvent.KEYCODE_MEDIA_REWIND -> "rewind"
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> "fast_forward"
        KeyEvent.KEYCODE_MENU,
        KeyEvent.KEYCODE_INFO -> "menu"
        else -> null
    }

    private fun handleRootBackExit() {
        val now = System.currentTimeMillis()
        if (now - lastBackPressMs < 2000L) {
            finish()
        } else {
            lastBackPressMs = now
            Toast.makeText(this, R.string.press_back_again, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showErrorOverlay(detail: String) {
        errorDetail.text = detail
        errorOverlay.visibility = View.VISIBLE
        retryButton.requestFocus()
    }

    private fun hideErrorOverlay() {
        errorOverlay.visibility = View.GONE
    }

    private fun enterImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private fun flushCookiesAsync() {
        ioExecutor.execute {
            try {
                CookieManager.getInstance().flush()
            } catch (_: Throwable) {
                // Ignore transient flush failures during shutdown.
            }
        }
    }

    private fun recoverFromRendererGone(didCrash: Boolean) {
        if (isFinishing || isDestroyed) return
        val lastUrl = try {
            webView.url?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
        } catch (_: Throwable) {
            null
        } ?: BuildConfig.OMNIVODS_URL

        try {
            rootContainer.removeView(webView)
            webView.removeJavascriptInterface("OmniVodsTV")
            webView.destroy()
        } catch (_: Throwable) {
            // Best-effort cleanup of dead WebView instance.
        }

        val fresh = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
        rootContainer.addView(fresh, 0)
        webView = fresh
        hasLoadedOnce = false
        loadingSpinner.visibility = View.VISIBLE
        configureWebView()
        Toast.makeText(
            this,
            if (didCrash) "Player crashed — reloading..." else "Low memory — reloading...",
            Toast.LENGTH_SHORT,
        ).show()
        webView.loadUrl(lastUrl)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE && ::webView.isInitialized) {
            try {
                webView.clearCache(false)
            } catch (_: Throwable) {
                // Ignore if WebView is already destroyed.
            }
        }
    }

    override fun onPause() {
        super.onPause()
        mediaSession?.isActive = false
        flushCookiesAsync()
        webView.onPause()
    }

    override fun onResume() {
        super.onResume()
        enterImmersiveMode()
        mediaSession?.isActive = true
        webView.onResume()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(selectLongPressRunnable)
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        webView.removeJavascriptInterface("OmniVodsTV")
        webView.destroy()
        ioExecutor.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val YOUTUBE_FORCE_H264_JS = """
            (function() {
              var isSlowCodec = function(t) {
                return typeof t === 'string' && /(av01|av1|vp09|vp9)/i.test(t);
              };
              if (window.MediaSource && MediaSource.isTypeSupported) {
                var origMse = MediaSource.isTypeSupported.bind(MediaSource);
                MediaSource.isTypeSupported = function(t) {
                  return isSlowCodec(t) ? false : origMse(t);
                };
              }
              if (window.HTMLMediaElement && HTMLMediaElement.prototype.canPlayType) {
                var origCanPlay = HTMLMediaElement.prototype.canPlayType;
                HTMLMediaElement.prototype.canPlayType = function(t) {
                  return isSlowCodec(t) ? '' : origCanPlay.call(this, t);
                };
              }
              if (navigator.mediaCapabilities && navigator.mediaCapabilities.decodingInfo) {
                var origDec = navigator.mediaCapabilities.decodingInfo.bind(navigator.mediaCapabilities);
                navigator.mediaCapabilities.decodingInfo = function(cfg) {
                  var ct = cfg && cfg.video && cfg.video.contentType;
                  if (isSlowCodec(ct)) {
                    return Promise.resolve({ supported: false, smooth: false, powerEfficient: false });
                  }
                  return origDec(cfg);
                };
              }
            })();
        """
    }
}
