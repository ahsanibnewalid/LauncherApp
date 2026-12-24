package com.ahsanibnewalid.launcherapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LauncherPrefs(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("launcher_preferences", Context.MODE_PRIVATE)

    fun pinned(): List<String> = p.getStringSet("favorite_apps", emptySet())?.toList().orEmpty().take(7)
    fun setPinned(value: List<String>) { p.edit().putStringSet("favorite_apps", value.distinct().take(7).toSet()).apply() }
    fun hidden(): Set<String> = p.getStringSet("hidden_apps", emptySet()) ?: emptySet()
    fun setHidden(value: Set<String>) { p.edit().putStringSet("hidden_apps", value).apply() }
    fun labels(): Map<String, String> {
        val json = runCatching { JSONObject(p.getString("custom_labels", "{}") ?: "{}") }.getOrDefault(JSONObject())
        return json.keys().asSequence().mapNotNull { key -> json.optString(key).takeIf { it.isNotBlank() }?.let { key to it } }.toMap()
    }
    fun setLabel(component: String, label: String?) {
        val json = runCatching { JSONObject(p.getString("custom_labels", "{}") ?: "{}") }.getOrDefault(JSONObject())
        if (label.isNullOrBlank()) json.remove(component) else json.put(component, label)
        p.edit().putString("custom_labels", json.toString()).apply()
    }
    fun autoOpenSingleMatch(): Boolean = p.getBoolean("auto_single_match", false)
    fun setAutoOpenSingleMatch(value: Boolean) { p.edit().putBoolean("auto_single_match", value).apply() }
    fun dim(): Float = p.getFloat("wallpaper_dim", 0.30f).coerceIn(0f, .8f)
    fun setDim(value: Float) { p.edit().putFloat("wallpaper_dim", value.coerceIn(0f, .8f)).apply() }
    fun popupFolders(): Map<String, List<String>> {
        val json = runCatching { JSONObject(p.getString("popup_folders", "{}") ?: "{}") }.getOrDefault(JSONObject())
        return json.keys().asSequence().associateWith { key ->
            val array = json.optJSONArray(key) ?: JSONArray()
            (0 until array.length()).mapNotNull { i -> array.optString(i).takeIf { it.isNotBlank() } }
        }
    }
    fun setPopupFolder(favorite: String, components: List<String>) {
        val json = runCatching { JSONObject(p.getString("popup_folders", "{}") ?: "{}") }.getOrDefault(JSONObject())
        if (components.isEmpty()) json.remove(favorite) else json.put(favorite, JSONArray(components.distinct()))
        p.edit().putString("popup_folders", json.toString()).apply()
    }
    fun notificationPreviews(): Boolean = p.getBoolean("notification_previews", true)
    fun setNotificationPreviews(value: Boolean) { p.edit().putBoolean("notification_previews", value).apply() }
    fun monochromeIcons(): Boolean = p.getBoolean("monochrome_white_icons", false)
    fun setMonochromeIcons(value: Boolean) { p.edit().putBoolean("monochrome_white_icons", value).apply() }
    fun grid(): Boolean = p.getBoolean("drawer_grid", false)
    fun setGrid(value: Boolean) { p.edit().putBoolean("drawer_grid", value).apply() }
    fun leftShortcut(): String = p.getString("left_shortcut", "") ?: ""
    fun rightShortcut(): String = p.getString("right_shortcut", "") ?: ""
    fun setShortcuts(left: String, right: String) { p.edit().putString("left_shortcut", left).putString("right_shortcut", right).apply() }

    fun exportJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("pinned", JSONArray(pinned()))
        root.put("hidden", JSONArray(hidden().toList()))
        root.put("labels", JSONObject(labels()))
        root.put("autoOpenSingleMatch", autoOpenSingleMatch())
        root.put("wallpaperDim", dim().toDouble())
        root.put("drawerGrid", grid())
        root.put("monochromeWhiteIcons", monochromeIcons())
        root.put("popupFolders", JSONObject().apply { popupFolders().forEach { (key, value) -> put(key, JSONArray(value)) } })
        root.put("notificationPreviews", notificationPreviews())
        root.put("leftShortcut", leftShortcut())
        root.put("rightShortcut", rightShortcut())
        return root.toString(2)
    }

    fun importJson(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        val pins = root.optJSONArray("pinned") ?: JSONArray()
        val hiddenArray = root.optJSONArray("hidden") ?: JSONArray()
        val labelsObject = root.optJSONObject("labels") ?: JSONObject()
        val foldersObject = root.optJSONObject("popupFolders") ?: JSONObject()
        val pinList = (0 until pins.length()).map { pins.getString(it) }.distinct().take(7)
        val hiddenSet = (0 until hiddenArray.length()).map { hiddenArray.getString(it) }.toSet()
        p.edit()
            .putStringSet("favorite_apps", pinList.toSet())
            .putStringSet("hidden_apps", hiddenSet)
            .putString("custom_labels", labelsObject.toString())
            .putBoolean("auto_single_match", root.optBoolean("autoOpenSingleMatch", false))
            .putFloat("wallpaper_dim", root.optDouble("wallpaperDim", 0.0).toFloat().coerceIn(0f, .8f))
            .putBoolean("drawer_grid", root.optBoolean("drawerGrid", false))
            .putBoolean("monochrome_white_icons", root.optBoolean("monochromeWhiteIcons", false))
            .putString("popup_folders", foldersObject.toString())
            .putBoolean("notification_previews", root.optBoolean("notificationPreviews", true))
            .putString("left_shortcut", root.optString("leftShortcut", ""))
            .putString("right_shortcut", root.optString("rightShortcut", ""))
            .apply()
        true
    }.getOrDefault(false)
}
