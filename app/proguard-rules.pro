# Keep TvJsBridge methods exposed via @JavascriptInterface
-keepclassmembers class com.omnivods.tv.TvJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
