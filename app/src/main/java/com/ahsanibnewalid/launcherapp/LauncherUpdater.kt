package com.ahsanibnewalid.launcherapp

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.os.Build
import android.provider.Settings
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class LauncherRelease(
    val versionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val notes: String
)

object LauncherUpdater {
    private const val API = "https://api.github.com/repos/ahsanibnewalid/LauncherApp/releases/latest"
    private const val PREFS = "launcher_updates"
    private const val CHECK_INTERVAL_MS = 12L * 60L * 60L * 1000L

    fun shouldCheck(context: Context): Boolean {
        val last = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getLong("last_check", 0L)
        return System.currentTimeMillis() - last >= CHECK_INTERVAL_MS
    }

    suspend fun checkLatest(context: Context, force: Boolean = false): LauncherRelease? =
        withContext(Dispatchers.IO) {
            if (!force && !shouldCheck(context)) return@withContext null
            val connection = (URL(API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "LauncherApp-Android")
            }
            try {
                if (connection.responseCode !in 200..299) return@withContext null
                val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                val assets = json.optJSONArray("assets") ?: return@withContext null
                var apkUrl: String? = null
                for (index in 0 until assets.length()) {
                    val asset = assets.optJSONObject(index) ?: continue
                    if (asset.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = asset.optString("browser_download_url").takeIf { it.startsWith("https://") }
                        if (apkUrl != null) break
                    }
                }
                val tag = json.optString("tag_name")
                val versionCode = tag.substringAfterLast('-').toIntOrNull()
                    ?: json.optJSONObject("assets")?.optInt("version_code")
                    ?: 0
                val currentVersion = if (Build.VERSION.SDK_INT >= 28) {
                    context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0).versionCode
                }
                context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong("last_check", System.currentTimeMillis()).apply()
                if (apkUrl == null || versionCode <= currentVersion) return@withContext null
                LauncherRelease(
                    versionCode = versionCode,
                    versionName = json.optString("name").ifBlank { tag },
                    downloadUrl = apkUrl,
                    notes = json.optString("body").take(1200)
                )
            } finally {
                connection.disconnect()
            }
        }

    fun enqueueDownload(context: Context, release: LauncherRelease): Long {
        val request = DownloadManager.Request(Uri.parse(release.downloadUrl))
            .setTitle("ORP Launcher update")
            .setDescription("Downloading ${release.versionName}")
            .setMimeType("application/vnd.android.package-archive")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .setDestinationInExternalFilesDir(
                context, Environment.DIRECTORY_DOWNLOADS, "ORP-Launcher-${release.versionCode}.apk"
            )
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        return manager.enqueue(request)
    }

    fun downloadStatus(context: Context, id: Long): Pair<Int, Int>? {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val cursor = manager.query(DownloadManager.Query().setFilterById(id)) ?: return null
        cursor.use {
            if (!it.moveToFirst()) return null
            val status = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
            val downloaded = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR))
            val total = it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES))
            return status to if (total > 0) (downloaded * 100 / total).coerceIn(0, 100) else 0
        }
    }

    fun install(context: Context, id: Long) {
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val apkUri = manager.getUriForDownloadedFile(id) ?: return
        if (Build.VERSION.SDK_INT >= 26 && !context.packageManager.canRequestPackageInstalls()) {
            val settings = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settings)
            return
        }
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(install)
    }
}
