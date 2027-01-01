package com.nabda.couples.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import com.nabda.couples.BuildConfig
import com.nabda.couples.data.model.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppUpdateInfo(
    val versionName: String,
    val isPrerelease: Boolean,
    val releaseNotes: String,
    val releaseHtmlUrl: String,
    val apkDownloadUrl: String,
    val apkFileName: String
) {
    /**
     * Resolves the dynamic release message fetched from GitHub Releases (never hardcoded to a single static string!).
     * Supports optional per-language markers inside the GitHub Release body:
     *   [ar] ...
     *   [en] ...
     *   [id] ...
     * If no language markers are used, returns the exact raw GitHub Release body as written on GitHub!
     */
    fun localizedNotes(lang: AppLanguage, fallback: String): String {
        val raw = releaseNotes.trim()
        if (raw.isBlank()) return fallback

        val sections = mutableMapOf<String, StringBuilder>()
        var currentTag: String? = null
        for (line in raw.lines()) {
            val trimmed = line.trim()
            val match = Regex("^\\[(ar|ar_gulf|ar_egypt|ar_levant|ar_msa|en|id)]\\s*(.*)$", RegexOption.IGNORE_CASE)
                .find(trimmed)
            if (match != null) {
                currentTag = match.groupValues[1].lowercase()
                val rest = match.groupValues[2]
                val sb = sections.getOrPut(currentTag) { StringBuilder() }
                if (rest.isNotBlank()) sb.appendLine(rest)
            } else if (currentTag != null) {
                sections.getOrPut(currentTag) { StringBuilder() }.appendLine(line)
            }
        }

        if (sections.isEmpty()) return raw

        val exactKey = lang.code.lowercase()
        val genericKey = when (lang) {
            AppLanguage.EN -> "en"
            AppLanguage.ID -> "id"
            else -> "ar"
        }
        return (sections[exactKey]?.toString()?.trim()?.takeIf { it.isNotBlank() }
            ?: sections[genericKey]?.toString()?.trim()?.takeIf { it.isNotBlank() }
            ?: sections["ar"]?.toString()?.trim()?.takeIf { it.isNotBlank() }
            ?: raw)
    }
}

object InAppUpdater {
    const val GITHUB_OWNER = "owis-coder"
    const val GITHUB_REPO = "nabda-app"

    // `/releases` lists BOTH stable releases AND beta/pre-releases (`--prerelease`)!
    private const val ALL_RELEASES_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases?per_page=10"
    private const val LATEST_RELEASE_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"

    /**
     * Checks GitHub Releases API (including pre-releases / beta versions) for a newer APK version
     * than BuildConfig.VERSION_NAME.
     */
    suspend fun checkForUpdate(includePrereleases: Boolean = true): AppUpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val endpoint = if (includePrereleases) ALL_RELEASES_URL else LATEST_RELEASE_URL
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Nabda-Android/${BuildConfig.VERSION_NAME}")
                connectTimeout = 10_000
                readTimeout = 10_000
            }
            if (conn.responseCode != HttpURLConnection.HTTP_OK) {
                conn.disconnect()
                return@withContext null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val json: JSONObject = if (includePrereleases) {
                val arr = JSONArray(body)
                var chosen: JSONObject? = null
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    if (!item.optBoolean("draft", false)) {
                        chosen = item
                        break
                    }
                }
                chosen ?: return@withContext null
            } else {
                JSONObject(body)
            }

            val tag = json.optString("tag_name", "").trim()
            val cleanRemote = tag.removePrefix("v").removePrefix("V")
            val cleanLocal = BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V")

            if (cleanRemote.isBlank() || !isNewerVersion(cleanRemote, cleanLocal)) {
                return@withContext null
            }

            val assets = json.optJSONArray("assets") ?: return@withContext null
            var apkUrl = ""
            var apkName = "nabda-update.apk"
            for (i in 0 until assets.length()) {
                val asset = assets.getJSONObject(i)
                val name = asset.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "")
                    apkName = name
                    break
                }
            }
            if (apkUrl.isBlank()) return@withContext null

            val htmlUrl = json.optString(
                "html_url",
                "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/tag/$tag"
            )

            AppUpdateInfo(
                versionName = cleanRemote,
                isPrerelease = json.optBoolean("prerelease", false),
                releaseNotes = json.optString("body", "").trim(),
                releaseHtmlUrl = htmlUrl,
                apkDownloadUrl = apkUrl,
                apkFileName = apkName
            )
        } catch (e: Exception) {
            Log.w("InAppUpdater", "checkForUpdate failed: ${e.message}")
            null
        }
    }

    /**
     * Opens the GitHub Release / APK download URL externally for users who choose "Download from GitHub".
     */
    fun openGitHubDownload(context: Context, update: AppUpdateInfo) {
        runCatching {
            val url = update.releaseHtmlUrl.ifBlank { update.apkDownloadUrl }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    /**
     * Downloads the APK inside the app and reports progress from 0f..1f.
     */
    suspend fun downloadApk(
        context: Context,
        update: AppUpdateInfo,
        onProgress: (Float) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val outFile = File(updatesDir, "nabda-update.apk")
            if (outFile.exists()) outFile.delete()

            val conn = (URL(update.apkDownloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Nabda-Android/${BuildConfig.VERSION_NAME}")
            }
            conn.connect()
            if (conn.responseCode !in 200..299) {
                conn.disconnect()
                return@withContext null
            }

            val total = conn.contentLengthLong.coerceAtLeast(1L)
            var downloaded = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        output.write(buffer, 0, read)
                        downloaded += read
                        onProgress((downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                    }
                    output.flush()
                }
            }
            conn.disconnect()
            outFile
        } catch (e: Exception) {
            Log.e("InAppUpdater", "downloadApk failed: ${e.message}")
            null
        }
    }

    /**
     * Triggers Android's native in-app package installer using FileProvider.
     */
    fun installApk(context: Context, apkFile: File): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val settingsIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(settingsIntent)
                return false
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            true
        } catch (e: Exception) {
            Log.e("InAppUpdater", "installApk failed: ${e.message}")
            false
        }
    }

    /**
     * Compares semver versions including beta/rc tags:
     * - `2.5.0-beta1` > `2.4.1`
     * - `2.5.0` (stable) > `2.5.0-beta1` (prerelease)
     * - `2.5.0-beta2` > `2.5.0-beta1`
     */
    fun isNewerVersion(remote: String, local: String): Boolean {
        val rSplit = remote.split("-", limit = 2)
        val lSplit = local.split("-", limit = 2)

        val rNums = rSplit[0].split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val lNums = lSplit[0].split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val maxLen = maxOf(rNums.size, lNums.size)
        for (i in 0 until maxLen) {
            val r = rNums.getOrElse(i) { 0 }
            val l = lNums.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }

        // Base numbers are equal (e.g. 2.5.0 vs 2.5.0-beta1)
        val rPre = rSplit.getOrNull(1)?.trim().orEmpty()
        val lPre = lSplit.getOrNull(1)?.trim().orEmpty()
        if (rPre.isEmpty() && lPre.isNotEmpty()) return true  // 2.5.0 > 2.5.0-beta1
        if (rPre.isNotEmpty() && lPre.isEmpty()) return false // 2.5.0-beta1 < 2.5.0
        if (rPre.isNotEmpty() && lPre.isNotEmpty()) {
            val rPreNum = rPre.filter(Char::isDigit).toIntOrNull() ?: 0
            val lPreNum = lPre.filter(Char::isDigit).toIntOrNull() ?: 0
            if (rPreNum != lPreNum) return rPreNum > lPreNum
            return rPre > lPre
        }
        return false
    }
}
