package com.ahsanibnewalid.launcherapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Debug
import android.os.Environment
import android.os.StatFs
import android.provider.ContactsContract
import android.provider.Settings
import android.app.ActivityManager
import android.content.pm.PackageManager
import android.os.Build
import android.Manifest
import androidx.core.content.ContextCompat
import java.util.Locale

data class ContactMatch(
    val id: Long,
    val name: String,
    val phone: String
)

sealed class LauncherCommandResult {
    data class Output(val text: String) : LauncherCommandResult()
    data class Launch(val intent: Intent, val fallbackUrl: String? = null) : LauncherCommandResult()
    data class Termux(val command: String) : LauncherCommandResult()
    data object None : LauncherCommandResult()
}

/** Intent-first integrations; no persistent worker, SDK, or background service is created. */
object DeepIntegrationEngine {
    private const val TERMUX = "com.termux"
    private val knownPackages = mapOf(
        "samsung-music" to "com.sec.android.app.music",
        "samsung-video" to "com.samsung.android.video",
        "notes" to "com.samsung.android.app.notes",
        "files" to "com.sec.android.app.myfiles",
        "gallery" to "com.sec.android.gallery3d",
        "google" to "com.google.android.googlequicksearchbox",
        "gemini" to "com.google.android.apps.bard",
        "maps" to "com.google.android.apps.maps",
        "gmail" to "com.google.android.gm",
        "drive" to "com.google.android.apps.docs",
        "photos" to "com.google.android.apps.photos",
        "whatsapp" to "com.whatsapp.w4b",
        "chatgpt" to "com.openai.chatgpt",
        "github" to "com.github.android",
        "facebook" to "com.facebook.katana",
        "facebook-lite" to "com.facebook.lite",
        "messenger" to "com.facebook.orca",
        "instagram" to "com.instagram.android",
        "tiktok" to "com.zhiliaoapp.musically",
        "capcut" to "com.lemon.lvoverseas"
    )

    fun execute(context: Context, rawInput: String): LauncherCommandResult {
        val input = rawInput.trim()
        if (input.isEmpty()) return LauncherCommandResult.None
        if (input.startsWith("$ ") || input.startsWith("! ")) return LauncherCommandResult.Termux(input.drop(2).trim())
        if (input.startsWith("/") || input.startsWith(">")) return localCommand(context, input.drop(1).trim())
        val lower = input.lowercase(Locale.ROOT)
        return when {
            lower.startsWith("map ") -> LauncherCommandResult.Launch(
                Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(input.drop(4)))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            lower.startsWith("nav ") -> LauncherCommandResult.Launch(
                Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(input.drop(4)))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            lower.startsWith("search google for ") -> webSearch(input.substringAfter("for ", ""))
            lower.startsWith("ask gemini ") -> appOrWeb(context, "gemini", "https://gemini.google.com/app")
            lower == "gemini voice" || lower == "hey gemini" -> {
                val intent = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                LauncherCommandResult.Launch(intent, "https://gemini.google.com")
            }
            lower == "quick note" || lower == "note" -> LauncherCommandResult.Launch(
                Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "")
                    .setPackage(knownPackages.getValue("notes")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "https://play.google.com/store/apps/details?id=${knownPackages.getValue("notes")}"
            )
            lower.startsWith("github ") -> githubAction(input.substringAfter(" ").trim())
            lower.startsWith("whatsapp ") -> whatsappNumber(input.substringAfter(" ").trim())
            lower.startsWith("chatgpt ") -> LauncherCommandResult.Launch(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://chatgpt.com/?q=" + Uri.encode(input.substringAfter(" "))))
                    .setPackage(knownPackages.getValue("chatgpt")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                "https://chatgpt.com/"
            )
            else -> LauncherCommandResult.None
        }
    }

    fun dispatch(context: Context, result: LauncherCommandResult): String? {
        return when (result) {
            is LauncherCommandResult.Output -> result.text
            is LauncherCommandResult.Termux -> {
                val termuxIntent = Intent("com.termux.RUN_COMMAND").apply {
                    setPackage(TERMUX)
                    putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                    putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-lc", result.command))
                    putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                    putExtra("com.termux.RUN_COMMAND_BACKGROUND", false)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(termuxIntent)
                    null
                } catch (_: ActivityNotFoundException) {
                    launchPackageOrStore(context, TERMUX)
                    "Termux is not installed. Install it to run shell commands."
                } catch (_: SecurityException) {
                    "Termux denied external command execution. Enable its RUN_COMMAND permission."
                }
            }
            is LauncherCommandResult.Launch -> {
                try {
                    context.startActivity(result.intent)
                    null
                } catch (_: Exception) {
                    result.fallbackUrl?.let { openUrl(context, it) }
                    "That app or action is unavailable; opened its fallback when possible."
                }
            }
            LauncherCommandResult.None -> null
        }
    }

    fun launchIntegration(context: Context, key: String): Boolean {
        val packageName = knownPackages[key] ?: return false
        val intent = when (key) {
            "github" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com"))
            "instagram" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.instagram.com"))
            "tiktok" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com"))
            "facebook" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.facebook.com"))
            "messenger" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.messenger.com"))
            else -> context.packageManager.getLaunchIntentForPackage(packageName)
        } ?: return launchPackageOrStore(context, packageName)
        intent.setPackage(packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrElse {
            launchPackageOrStore(context, packageName)
        }
    }

    fun uninstallApp(context: Context, packageName: String) {
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    fun isRemovable(context: Context, packageName: String): Boolean = runCatching {
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getApplicationInfo(packageName, 0)
        }
        val system = info.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
        val updated = info.flags and android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
        !system || updated
    }.getOrDefault(false)

    fun freeRam(context: Context): String {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memory = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(memory)
        return "Free RAM: ${memory.availMem / (1024 * 1024)} MB / ${memory.totalMem / (1024 * 1024)} MB"
    }

    fun searchContacts(context: Context, query: String, limit: Int = 12): List<ContactMatch> {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return emptyList()
        if (query.isBlank()) return emptyList()
        val result = mutableListOf<ContactMatch>()
        val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.CONTACT_ID, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER)
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
        val term = "%$query%"
        context.contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI, projection, selection, arrayOf(term, term), ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " COLLATE LOCALIZED LIMIT $limit")?.use { cursor ->
            val idCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val phoneCol = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (cursor.moveToNext()) result += ContactMatch(cursor.getLong(idCol), cursor.getString(nameCol).orEmpty(), cursor.getString(phoneCol).orEmpty())
        }
        return result.distinctBy { it.id to it.phone }
    }

    fun callIntent(phone: String) = Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone)))
    fun smsIntent(phone: String) = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(phone)))
    fun whatsappIntent(phone: String): Intent {
        val digits = phone.filter(Char::isDigit)
        return Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
    }

    fun launchSamsungDownloads(context: Context): Boolean = openUrl(context, "content://com.sec.android.app.myfiles.FileProvider/root/downloads")
    fun launchSamsungGalleryScreenshots(context: Context): Boolean = launchPackageOrStore(context, knownPackages.getValue("gallery"))

    private fun localCommand(context: Context, command: String): LauncherCommandResult {
        val parts = command.split(Regex("\\s+"), limit = 2)
        return when (parts.firstOrNull()?.lowercase(Locale.ROOT)) {
            "apps" -> LauncherCommandResult.Output("Use the app drawer to browse installed apps.")
            "ram" -> LauncherCommandResult.Output(freeRam(context))
            "wifi" -> LauncherCommandResult.Launch(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "bt", "bluetooth" -> LauncherCommandResult.Launch(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "settings" -> LauncherCommandResult.Launch(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "theme" -> LauncherCommandResult.Output("Open launcher Settings → Appearance to change theme.")
            "backup" -> LauncherCommandResult.Output("Open launcher Settings → Backup to export or restore your configuration.")
            "uninstall" -> LauncherCommandResult.Output("Select an app in the drawer, long-press it, then choose Uninstall.")
            "hide" -> LauncherCommandResult.Output("Select an app in the drawer, long-press it, then choose Hide.")
            else -> LauncherCommandResult.Output("Unknown command. Try /apps, /ram, /wifi, /bt, /settings, /theme or /backup.")
        }
    }

    private fun webSearch(query: String) = LauncherCommandResult.Launch(
        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(query))).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )

    private fun githubAction(action: String): LauncherCommandResult {
        val url = when (action.lowercase(Locale.ROOT)) {
            "repos", "repositories" -> "https://github.com"
            "prs", "pulls", "pull-requests" -> "https://github.com/pulls"
            "issues" -> "https://github.com/issues"
            "notifications" -> "https://github.com/notifications"
            else -> "https://github.com"
        }
        return LauncherCommandResult.Launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), url)
    }

    private fun whatsappNumber(number: String): LauncherCommandResult {
        val digits = number.filter(Char::isDigit)
        return if (digits.length in 8..15) LauncherCommandResult.Launch(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            "https://wa.me/$digits"
        ) else LauncherCommandResult.Output("Usage: whatsapp <international-number>")
    }

    private fun appOrWeb(context: Context, key: String, fallback: String): LauncherCommandResult {
        val packageName = knownPackages.getValue(key)
        val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(Intent.ACTION_VIEW, Uri.parse(fallback))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return LauncherCommandResult.Launch(intent, fallback)
    }

    private fun launchPackageOrStore(context: Context, packageName: String): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        return if (launch != null) runCatching { context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
        else openUrl(context, "https://play.google.com/store/apps/details?id=$packageName")
    }

    private fun openUrl(context: Context, url: String): Boolean =
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }.getOrDefault(false)
}
