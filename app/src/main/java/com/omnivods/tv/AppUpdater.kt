package com.omnivods.tv

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Checks GitHub Releases for newer versions of OmniVODs TV and handles
 * in-app APK download + native Android package installer launch.
 */
class AppUpdater(private val activity: Activity) {

    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    private var downloading = false

    fun checkForUpdate(onResultJson: (String) -> Unit) {
        executor.execute {
            try {
                val conn = (URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "OmniVODsTV/${BuildConfig.VERSION_NAME}")
                }
                val code = conn.responseCode
                if (code != HttpURLConnection.HTTP_OK) {
                    conn.disconnect()
                    onResultJson(
                        JSONObject()
                            .put("available", false)
                            .put("currentVersion", BuildConfig.VERSION_NAME)
                            .put("error", "HTTP $code")
                            .toString()
                    )
                    return@execute
                }
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val root = JSONObject(body)
                val tagName = root.optString("tag_name", "").trim()
                val latestVer = tagName.removePrefix("v").removePrefix("V")
                val notes = root.optString("body", "").take(600)
                val assets = root.optJSONArray("assets")

                var apkUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = asset.optString("browser_download_url", "")
                            if (name.equals("omnivods-tv.apk", ignoreCase = true)) break
                        }
                    }
                }

                val isNewer = latestVer.isNotEmpty() &&
                    apkUrl.isNotEmpty() &&
                    compareSemver(latestVer, BuildConfig.VERSION_NAME) > 0

                val res = JSONObject()
                    .put("available", isNewer)
                    .put("currentVersion", BuildConfig.VERSION_NAME)
                    .put("latestVersion", latestVer.ifEmpty { BuildConfig.VERSION_NAME })
                    .put("downloadUrl", apkUrl)
                    .put("notes", notes)
                onResultJson(res.toString())
            } catch (e: Exception) {
                onResultJson(
                    JSONObject()
                        .put("available", false)
                        .put("currentVersion", BuildConfig.VERSION_NAME)
                        .put("error", e.message ?: "Update check failed")
                        .toString()
                )
            }
        }
    }

    fun downloadAndInstall(
        downloadUrl: String,
        onProgress: (Int) -> Unit,
        onError: (String) -> Unit,
    ) {
        if (downloading) return
        if (!isAllowedDownloadUrl(downloadUrl)) {
            onError("Untrusted download URL")
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !activity.packageManager.canRequestPackageInstalls()
        ) {
            activity.runOnUiThread {
                Toast.makeText(
                    activity,
                    "Allow 'Install unknown apps' for OmniVODs TV, then press Back and click Install Update again.",
                    Toast.LENGTH_LONG,
                ).show()
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${activity.packageName}"),
                )
                activity.startActivity(intent)
            }
            onError("Permission required: enable 'Install unknown apps' and retry.")
            return
        }

        downloading = true
        executor.execute {
            try {
                onProgress(0)
                val updatesDir = File(activity.cacheDir, "updates").apply { mkdirs() }
                val outFile = File(updatesDir, "omnivods-tv-update.apk")
                if (outFile.exists()) outFile.delete()

                var currentUrl = downloadUrl
                var redirects = 0
                var conn: HttpURLConnection
                while (true) {
                    conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 15000
                        readTimeout = 30000
                        setRequestProperty("User-Agent", "OmniVODsTV/${BuildConfig.VERSION_NAME}")
                    }
                    val status = conn.responseCode
                    if (status in 300..399 && redirects < 5) {
                        val loc = conn.getHeaderField("Location") ?: break
                        conn.disconnect()
                        currentUrl = loc
                        redirects++
                    } else {
                        break
                    }
                }

                if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                    val status = conn.responseCode
                    conn.disconnect()
                    onError("Download failed (HTTP $status)")
                    return@execute
                }

                val total = conn.contentLengthLong
                var downloaded = 0L
                var lastPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(16 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            downloaded += n
                            if (total > 0) {
                                val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                                if (pct != lastPct) {
                                    lastPct = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
                conn.disconnect()
                onProgress(100)

                val apkUri = FileProvider.getUriForFile(
                    activity,
                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                    outFile,
                )
                activity.runOnUiThread {
                    try {
                        @Suppress("DEPRECATION")
                        val installIntent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                            data = apkUri
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                        }
                        activity.startActivity(installIntent)
                    } catch (_: Exception) {
                        val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(apkUri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        activity.startActivity(fallbackIntent)
                    }
                }
            } catch (e: Exception) {
                onError(e.message ?: "Download failed")
            } finally {
                downloading = false
            }
        }
    }

    private fun isAllowedDownloadUrl(url: String): Boolean {
        val u = Uri.parse(url)
        val host = u.host?.lowercase() ?: return false
        return u.scheme == "https" && (
            host == "github.com" ||
                host.endsWith(".githubusercontent.com") ||
                host == "omnivods.com"
            )
    }

    private fun compareSemver(a: String, b: String): Int {
        val pa = a.split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val len = maxOf(pa.size, pb.size)
        for (i in 0 until len) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }

    companion object {
        private const val LATEST_RELEASE_API =
            "https://api.github.com/repos/Qwal-1/OmniVODs-TV/releases/latest"
    }
}
