package com.ahsanibnewalid.launcherapp.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LauncherPrefs(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("launcher_preferences", Context.MODE_PRIVATE)

    enum class Mood(val key: String, val title: String, val defaultLimit: Int) {
        FOCUS("focus", "Focus Mode", 4),
        DAILY("daily", "Daily Mode", 8),
        WORK("work", "All-Access / Work Mode", 15)
    }

    fun pinned(): List<String> = p.getStringSet("favorite_apps", emptySet())?.toList().orEmpty()
    fun setPinned(value: List<String>) { p.edit().putStringSet("favorite_apps", value.distinct().toSet()).apply() }

    fun mood(): Mood = runCatching { Mood.valueOf(p.getString("active_mood", "DAILY") ?: "DAILY") }.getOrDefault(Mood.DAILY)
    fun setMood(value: Mood) {
        if (!p.getBoolean("mood_pins_initialized_" + value.key, false)) setMoodPins(value, pinned())
        p.edit().putString("active_mood", value.name).apply()
    }
    fun moodPins(mood: Mood): List<String> {
        val json = runCatching { JSONObject(p.getString("mood_pins", "{}") ?: "{}") }.getOrDefault(JSONObject())
        val array = json.optJSONArray(mood.key) ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
    }
    fun setMoodPins(mood: Mood, components: List<String>) {
        val json = runCatching { JSONObject(p.getString("mood_pins", "{}") ?: "{}") }.getOrDefault(JSONObject())
        json.put(mood.key, JSONArray(components.distinct()))
        p.edit().putString("mood_pins", json.toString()).putBoolean("mood_pins_initialized_" + mood.key, true).apply()
    }
    fun effectivePins(): List<String> {
        val selected = mood()
        val configured = p.getBoolean("mood_pins_initialized_" + selected.key, false)
        val source = if (configured) moodPins(selected) else pinned()
        val limit = when {
            unlimitedFavorites() || favoritesLimit() == Int.MAX_VALUE -> Int.MAX_VALUE
            moodLimitEnabled() -> favoritesLimit().coerceAtMost(selected.defaultLimit)
            else -> favoritesLimit()
        }
        return source.take(limit)
    }

    fun favoritesLimit(): Int {
        val stored = p.getInt("favorites_limit", 8)
        return if (stored == -1 || stored == Int.MAX_VALUE) Int.MAX_VALUE else stored.coerceIn(3, 15)
    }
    fun setFavoritesLimit(value: Int) {
        p.edit().putInt("favorites_limit", if (value == -1 || value == Int.MAX_VALUE) Int.MAX_VALUE else value.coerceIn(3, 15)).apply()
    }
    fun unlimitedFavorites(): Boolean = p.getBoolean("favorites_unlimited", false) || favoritesLimit() == Int.MAX_VALUE
    fun setUnlimitedFavorites(value: Boolean) {
        p.edit().putBoolean("favorites_unlimited", value)
            .putInt("favorites_limit", if (value) Int.MAX_VALUE else 8).apply()
    }
    fun moodLimitEnabled(): Boolean = p.getBoolean("mood_limit_enabled", true)
    fun setMoodLimitEnabled(value: Boolean) { p.edit().putBoolean("mood_limit_enabled", value).apply() }

    fun enabledWidgetPages(): Set<String> = p.getStringSet("widget_pages", setOf("clock", "media", "utilities", "scratchpad", "android"))?.toSet() ?: setOf("clock")
    fun setEnabledWidgetPages(value: Set<String>) { p.edit().putStringSet("widget_pages", value + "clock").apply() }
    fun widgetPageOrder(): List<String> = p.getString("widget_page_order", "clock,media,utilities,scratchpad,android")!!.split(",").filter(String::isNotBlank)
    fun setWidgetPageOrder(value: List<String>) { p.edit().putString("widget_page_order", (listOf("clock") + value.filter { it != "clock" }.distinct()).joinToString(",")).apply() }
    fun widgetHeight(): String = p.getString("widget_height", "medium") ?: "medium"
    fun setWidgetHeight(value: String) { p.edit().putString("widget_height", value.takeIf { it in setOf("compact", "medium", "tall") } ?: "medium").apply() }
    fun widgetCardOpacity(): Float = p.getFloat("widget_card_opacity", .18f).coerceIn(0f, .4f)
    fun setWidgetCardOpacity(value: Float) { p.edit().putFloat("widget_card_opacity", value.coerceIn(0f, .4f)).apply() }
    fun resetWidgetSettings() {
        p.edit().putStringSet("widget_pages", setOf("clock", "media", "utilities", "scratchpad", "android"))
            .putString("widget_page_order", "clock,media,utilities,scratchpad,android")
            .putString("widget_height", "medium").putFloat("widget_card_opacity", .18f).apply()
    }

    fun scratchpadItems(): List<String> {
        val array = runCatching { JSONArray(p.getString("scratchpad_items", "[]") ?: "[]") }.getOrDefault(JSONArray())
        return (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }.take(30)
    }
    fun setScratchpadItems(value: List<String>) { p.edit().putString("scratchpad_items", JSONArray(value.filter(String::isNotBlank).take(30)).toString()).apply() }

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
    fun dim(): Float = p.getFloat("wallpaper_dim", 0.30f).coerceIn(0f, .85f)
    fun setDim(value: Float) { p.edit().putFloat("wallpaper_dim", value.coerceIn(0f, .85f)).apply() }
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

    // Theme & layout engine. Stable string values keep JSON backups forward-compatible.
    fun accentPreset() = p.getString("theme_accent", "mint") ?: "mint"
    fun setAccentPreset(v: String) { p.edit().putString("theme_accent", v.takeIf { it in setOf("white","mint","cyan","amber","lavender","wallpaper") } ?: "mint").apply() }
    fun textTone() = p.getString("theme_text_tone", "white") ?: "white"
    fun setTextTone(v: String) { p.edit().putString("theme_text_tone", v.takeIf { it in setOf("white","cream") } ?: "white").apply() }
    fun textShadow() = p.getString("theme_text_shadow", "subtle") ?: "subtle"
    fun setTextShadow(v: String) { p.edit().putString("theme_text_shadow", v.takeIf { it in setOf("off","subtle","strong") } ?: "subtle").apply() }
    fun fontStyle() = p.getString("theme_font", "sans") ?: "sans"
    fun setFontStyle(v: String) { p.edit().putString("theme_font", v.takeIf { it in setOf("sans","mono","rounded","serif") } ?: "sans").apply() }
    fun appLabelSize() = p.getFloat("theme_label_size", 16f).coerceIn(14f,22f)
    fun setAppLabelSize(v: Float) { p.edit().putFloat("theme_label_size",v.coerceIn(14f,22f)).apply() }
    fun rowSpacing() = p.getString("theme_row_spacing","balanced") ?: "balanced"
    fun setRowSpacing(v: String) { p.edit().putString("theme_row_spacing",v.takeIf { it in setOf("compact","balanced","relaxed") } ?: "balanced").apply() }
    fun showAppIcons() = p.getBoolean("theme_show_icons",true)
    fun setShowAppIcons(v: Boolean) { p.edit().putBoolean("theme_show_icons",v).apply() }
    fun iconSize() = p.getFloat("theme_icon_size",28f).coerceIn(20f,40f)
    fun setIconSize(v: Float) { p.edit().putFloat("theme_icon_size",v.coerceIn(20f,40f)).apply() }
    fun iconMask() = p.getString("theme_icon_mask","original") ?: "original"
    fun setIconMask(v: String) { p.edit().putString("theme_icon_mask",v.takeIf { it in setOf("original","circle","squircle","monochrome","dots") } ?: "original").apply() }
    fun clockStyle() = p.getString("theme_clock_style","large") ?: "large"
    fun setClockStyle(v: String) { p.edit().putString("theme_clock_style",v.takeIf { it in setOf("large","outlined","compact","hidden") } ?: "large").apply() }
    fun clockScale() = p.getString("theme_clock_scale","large") ?: "large"
    fun setClockScale(v: String) { p.edit().putString("theme_clock_scale",v.takeIf { it in setOf("small","medium","large") } ?: "large").apply() }
    fun use24HourClock() = p.getBoolean("theme_clock_24h",false)
    fun setUse24HourClock(v: Boolean) { p.edit().putBoolean("theme_clock_24h",v).apply() }
    fun showClockDate() = p.getBoolean("theme_clock_date",true)
    fun setShowClockDate(v: Boolean) { p.edit().putBoolean("theme_clock_date",v).apply() }
    fun showClockBattery() = p.getBoolean("theme_clock_battery",true)
    fun setShowClockBattery(v: Boolean) { p.edit().putBoolean("theme_clock_battery",v).apply() }
    fun showClockAlarm() = p.getBoolean("theme_clock_alarm",true)
    fun setShowClockAlarm(v: Boolean) { p.edit().putBoolean("theme_clock_alarm",v).apply() }

    fun applyThemePreset(preset: String) {
        val e = p.edit()
        when (preset) {
            "niagara" -> e.putString("theme_accent","mint").putString("theme_text_tone","white").putString("theme_text_shadow","subtle").putString("theme_font","sans").putFloat("theme_label_size",16f).putString("theme_row_spacing","balanced").putBoolean("theme_show_icons",true).putFloat("theme_icon_size",28f).putString("theme_icon_mask","original").putString("theme_clock_style","large")
            "terminal" -> e.putString("theme_accent","mint").putString("theme_text_tone","cream").putString("theme_text_shadow","off").putString("theme_font","mono").putFloat("theme_label_size",16f).putString("theme_row_spacing","compact").putBoolean("theme_show_icons",true).putFloat("theme_icon_size",24f).putString("theme_icon_mask","monochrome").putString("theme_clock_style","compact")
            "minimal" -> e.putString("theme_accent","white").putString("theme_text_tone","white").putString("theme_text_shadow","off").putString("theme_font","sans").putFloat("theme_label_size",18f).putString("theme_row_spacing","relaxed").putBoolean("theme_show_icons",false).putFloat("theme_icon_size",20f).putString("theme_icon_mask","dots").putString("theme_clock_style","hidden")
            else -> { resetTheme(); return }
        }
        e.apply()
    }
    fun resetTheme() {
        p.edit().putFloat("wallpaper_dim", 0.30f).remove("theme_accent").remove("theme_text_tone").remove("theme_text_shadow").remove("theme_font").remove("theme_label_size").remove("theme_row_spacing").remove("theme_show_icons").remove("theme_icon_size").remove("theme_icon_mask").remove("theme_clock_style").remove("theme_clock_scale").remove("theme_clock_24h").remove("theme_clock_date").remove("theme_clock_battery").remove("theme_clock_alarm").apply()
    }

    fun exportJson(): String {
        val root = JSONObject()
        root.put("version", 3)
        root.put("pinned", JSONArray(pinned()))
        root.put("mood", mood().name)
        root.put("moodPins", JSONObject().apply { Mood.values().forEach { put(it.key, JSONArray(moodPins(it))) } })
        root.put("moodPinsConfigured", JSONObject().apply {
            Mood.values().forEach { put(it.key, p.getBoolean("mood_pins_initialized_" + it.key, false)) }
        })
        root.put("favoritesLimit", favoritesLimit())
        root.put("unlimitedFavorites", unlimitedFavorites())
        root.put("moodLimitEnabled", moodLimitEnabled())
        root.put("enabledWidgetPages", JSONArray(enabledWidgetPages().toList()))
        root.put("widgetPageOrder", JSONArray(widgetPageOrder()))
        root.put("widgetHeight", widgetHeight())
        root.put("widgetCardOpacity", widgetCardOpacity().toDouble())
        root.put("scratchpadItems", JSONArray(scratchpadItems()))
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
        root.put("theme", JSONObject().apply {
            put("accent",accentPreset()); put("textTone",textTone()); put("textShadow",textShadow())
            put("font",fontStyle()); put("labelSize",appLabelSize().toDouble()); put("rowSpacing",rowSpacing())
            put("showIcons",showAppIcons()); put("iconSize",iconSize().toDouble()); put("iconMask",iconMask())
            put("clockStyle",clockStyle()); put("clockScale",clockScale()); put("clock24h",use24HourClock())
            put("clockDate",showClockDate()); put("clockBattery",showClockBattery()); put("clockAlarm",showClockAlarm())
        })
        return root.toString(2)
    }

    fun importJson(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        val pins = root.optJSONArray("pinned") ?: JSONArray()
        val hiddenArray = root.optJSONArray("hidden") ?: JSONArray()
        val labelsObject = root.optJSONObject("labels") ?: JSONObject()
        val foldersObject = root.optJSONObject("popupFolders") ?: JSONObject()
        val moodPinsObject = root.optJSONObject("moodPins") ?: JSONObject()
        val moodPinsConfigured = root.optJSONObject("moodPinsConfigured")
        val pageArray = root.optJSONArray("enabledWidgetPages") ?: JSONArray()
        val orderArray = root.optJSONArray("widgetPageOrder") ?: JSONArray()
        val scratchArray = root.optJSONArray("scratchpadItems") ?: JSONArray()
        val pinList = (0 until pins.length()).map { pins.getString(it) }.distinct()
        val hiddenSet = (0 until hiddenArray.length()).map { hiddenArray.getString(it) }.toSet()
        val pages = (0 until pageArray.length()).map { pageArray.getString(it) }.filter { it in setOf("clock", "media", "utilities", "scratchpad", "android") }.toSet() + "clock"
        val order = (0 until orderArray.length()).map { orderArray.getString(it) }
        val scratch = (0 until scratchArray.length()).map { scratchArray.getString(it) }.take(30)
        val theme = root.optJSONObject("theme") ?: JSONObject()
        val moods = JSONObject().apply { Mood.values().forEach { mood -> put(mood.key, moodPinsObject.optJSONArray(mood.key) ?: JSONArray()) } }
        p.edit()
            .putStringSet("favorite_apps", pinList.toSet())
            .putString("active_mood", runCatching { Mood.valueOf(root.optString("mood", "DAILY")).name }.getOrDefault("DAILY"))
            .putString("mood_pins", moods.toString())
            .putBoolean("mood_pins_initialized_focus", moodPinsConfigured?.optBoolean("focus", moodPinsObject.has("focus")) ?: moodPinsObject.has("focus"))
            .putBoolean("mood_pins_initialized_daily", moodPinsConfigured?.optBoolean("daily", moodPinsObject.has("daily")) ?: moodPinsObject.has("daily"))
            .putBoolean("mood_pins_initialized_work", moodPinsConfigured?.optBoolean("work", moodPinsObject.has("work")) ?: moodPinsObject.has("work"))
            .putInt("favorites_limit", root.optInt("favoritesLimit", 8).let { if (it == -1 || it == Int.MAX_VALUE) Int.MAX_VALUE else it.coerceIn(3, 15) })
            .putBoolean("favorites_unlimited", root.optBoolean("unlimitedFavorites", false))
            .putBoolean("mood_limit_enabled", root.optBoolean("moodLimitEnabled", true))
            .putStringSet("widget_pages", pages)
            .putString("widget_page_order", (listOf("clock") + order.filter { it != "clock" }.distinct()).joinToString(","))
            .putString("widget_height", root.optString("widgetHeight", "medium").takeIf { it in setOf("compact", "medium", "tall") } ?: "medium")
            .putFloat("widget_card_opacity", root.optDouble("widgetCardOpacity", .18).toFloat().coerceIn(0f, .4f))
            .putString("scratchpad_items", JSONArray(scratch).toString())
            .putStringSet("hidden_apps", hiddenSet)
            .putString("custom_labels", labelsObject.toString())
            .putBoolean("auto_single_match", root.optBoolean("autoOpenSingleMatch", false))
            .putFloat("wallpaper_dim", root.optDouble("wallpaperDim", 0.30).toFloat().coerceIn(0f, .85f))
            .putBoolean("drawer_grid", root.optBoolean("drawerGrid", false))
            .putBoolean("monochrome_white_icons", root.optBoolean("monochromeWhiteIcons", false))
            .putString("popup_folders", foldersObject.toString())
            .putBoolean("notification_previews", root.optBoolean("notificationPreviews", true))
            .putString("left_shortcut", root.optString("leftShortcut", ""))
            .putString("right_shortcut", root.optString("rightShortcut", ""))
            .putString("theme_accent",theme.optString("accent","mint").takeIf { it in setOf("white","mint","cyan","amber","lavender","wallpaper") } ?: "mint")
            .putString("theme_text_tone",theme.optString("textTone","white").takeIf { it in setOf("white","cream") } ?: "white")
            .putString("theme_text_shadow",theme.optString("textShadow","subtle").takeIf { it in setOf("off","subtle","strong") } ?: "subtle")
            .putString("theme_font",theme.optString("font","sans").takeIf { it in setOf("sans","mono","rounded","serif") } ?: "sans")
            .putFloat("theme_label_size",theme.optDouble("labelSize",16.0).toFloat().coerceIn(14f,22f))
            .putString("theme_row_spacing",theme.optString("rowSpacing","balanced").takeIf { it in setOf("compact","balanced","relaxed") } ?: "balanced")
            .putBoolean("theme_show_icons",theme.optBoolean("showIcons",true))
            .putFloat("theme_icon_size",theme.optDouble("iconSize",28.0).toFloat().coerceIn(20f,40f))
            .putString("theme_icon_mask",theme.optString("iconMask","original").takeIf { it in setOf("original","circle","squircle","monochrome","dots") } ?: "original")
            .putString("theme_clock_style",theme.optString("clockStyle","large").takeIf { it in setOf("large","outlined","compact","hidden") } ?: "large")
            .putString("theme_clock_scale",theme.optString("clockScale","large").takeIf { it in setOf("small","medium","large") } ?: "large")
            .putBoolean("theme_clock_24h",theme.optBoolean("clock24h",false))
            .putBoolean("theme_clock_date",theme.optBoolean("clockDate",true))
            .putBoolean("theme_clock_battery",theme.optBoolean("clockBattery",true))
            .putBoolean("theme_clock_alarm",theme.optBoolean("clockAlarm",true))
            .apply()
        true
    }.getOrDefault(false)
}
