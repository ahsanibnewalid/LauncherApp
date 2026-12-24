package com.ahsanibnewalid.launcherapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ahsanibnewalid.launcherapp.data.LauncherPrefs

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LauncherSettingsSheet(
    prefs: LauncherPrefs,
    appComponents: List<String>,
    hiddenPackages: Set<String>,
    onUnhide: (String) -> Unit,
    onClose: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onAddWidget: () -> Unit = {},
    onThemeChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    var autoMatch by remember { mutableStateOf(prefs.autoOpenSingleMatch()) }
    var dim by remember { mutableFloatStateOf(prefs.dim()) }
    var grid by remember { mutableStateOf(prefs.grid()) }
    var monochrome by remember { mutableStateOf(prefs.monochromeIcons()) }
    var notificationPreviews by remember { mutableStateOf(prefs.notificationPreviews()) }
    var notificationAccess by remember { mutableStateOf(isNotificationAccessGranted(context)) }
    var left by remember { mutableStateOf(prefs.leftShortcut()) }
    var right by remember { mutableStateOf(prefs.rightShortcut()) }
    var backup by remember { mutableStateOf("") }
    var favoritesLimit by remember { mutableIntStateOf(prefs.favoritesLimit()) }
    var unlimited by remember { mutableStateOf(prefs.unlimitedFavorites()) }
    var moodLimit by remember { mutableStateOf(prefs.moodLimitEnabled()) }
    var mood by remember { mutableStateOf(prefs.mood()) }
    var pages by remember { mutableStateOf(prefs.enabledWidgetPages()) }
    var order by remember { mutableStateOf(prefs.widgetPageOrder()) }
    var height by remember { mutableStateOf(prefs.widgetHeight()) }
    var opacity by remember { mutableFloatStateOf(prefs.widgetCardOpacity()) }
    var accent by remember { mutableStateOf(prefs.accentPreset()) }
    var textTone by remember { mutableStateOf(prefs.textTone()) }
    var textShadow by remember { mutableStateOf(prefs.textShadow()) }
    var fontStyle by remember { mutableStateOf(prefs.fontStyle()) }
    var labelSize by remember { mutableFloatStateOf(prefs.appLabelSize()) }
    var rowSpacing by remember { mutableStateOf(prefs.rowSpacing()) }
    var showIcons by remember { mutableStateOf(prefs.showAppIcons()) }
    var iconSize by remember { mutableFloatStateOf(prefs.iconSize()) }
    var iconMask by remember { mutableStateOf(prefs.iconMask()) }
    var clockStyle by remember { mutableStateOf(prefs.clockStyle()) }
    var clockScale by remember { mutableStateOf(prefs.clockScale()) }
    var clock24h by remember { mutableStateOf(prefs.use24HourClock()) }
    var clockDate by remember { mutableStateOf(prefs.showClockDate()) }
    var clockBattery by remember { mutableStateOf(prefs.showClockBattery()) }
    var clockAlarm by remember { mutableStateOf(prefs.showClockAlarm()) }
    val labels = remember(appComponents) { appComponents }
    val pageLabels = listOf("media" to "Media controller", "utilities" to "Quick utilities", "scratchpad" to "Scratchpad / Todo", "android" to "Android widgets")

    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("Launcher settings", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Text("Appearance & layout", style = MaterialTheme.typography.titleLarge)
            Text("One-tap themes", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("niagara" to "Niagara Dark", "terminal" to "Terminal Hacker", "minimal" to "Ultra-Minimal Text").forEach { (key, title) ->
                    FilterChip(selected = false, onClick = {
                        prefs.applyThemePreset(key)
                        accent = prefs.accentPreset(); textTone = prefs.textTone(); textShadow = prefs.textShadow()
                        fontStyle = prefs.fontStyle(); labelSize = prefs.appLabelSize(); rowSpacing = prefs.rowSpacing()
                        showIcons = prefs.showAppIcons(); iconSize = prefs.iconSize(); iconMask = prefs.iconMask()
                        clockStyle = prefs.clockStyle(); clockScale = prefs.clockScale()
                        onThemeChanged()
                    }, label = { Text(title, maxLines = 1) })
                }
            }
            OutlinedButton(onClick = {
                prefs.resetTheme()
                dim = prefs.dim()
                accent = prefs.accentPreset(); textTone = prefs.textTone(); textShadow = prefs.textShadow()
                fontStyle = prefs.fontStyle(); labelSize = prefs.appLabelSize(); rowSpacing = prefs.rowSpacing()
                showIcons = prefs.showAppIcons(); iconSize = prefs.iconSize(); iconMask = prefs.iconMask()
                clockStyle = prefs.clockStyle(); clockScale = prefs.clockScale()
                clock24h = prefs.use24HourClock(); clockDate = prefs.showClockDate()
                clockBattery = prefs.showClockBattery(); clockAlarm = prefs.showClockAlarm()
                onThemeChanged()
            }, modifier = Modifier.fillMaxWidth()) { Text("Reset theme to default") }

            Text("Accent color")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("white" to "Pure White", "mint" to "AMOLED Mint", "cyan" to "Cyber Cyan",
                    "amber" to "Warm Amber", "lavender" to "Soft Lavender", "wallpaper" to "Wallpaper Dynamic").forEach { (key, title) ->
                    FilterChip(selected = accent == key, onClick = { accent = key; prefs.setAccentPreset(key); onThemeChanged() }, label = { Text(title) })
                }
            }
            Text("Text color")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = textTone == "white", onClick = { textTone = "white"; prefs.setTextTone(textTone); onThemeChanged() }, label = { Text("Crisp White") })
                FilterChip(selected = textTone == "cream", onClick = { textTone = "cream"; prefs.setTextTone(textTone); onThemeChanged() }, label = { Text("Warm Cream") })
            }
            Text("Text shadow: " + textShadow)
            Slider(value = when (textShadow) { "off" -> 0f; "strong" -> 2f; else -> 1f }, onValueChange = {
                textShadow = when (it.toInt()) { 0 -> "off"; 2 -> "strong"; else -> "subtle" }
                prefs.setTextShadow(textShadow); onThemeChanged()
            }, valueRange = 0f..2f, steps = 1)
            Text("Wallpaper black scrim: " + (dim * 100).toInt() + "%")
            Slider(value = dim, onValueChange = { dim = it; prefs.setDim(it); onThemeChanged() }, valueRange = 0f..0.85f)

            Text("Typography & app rows", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("sans" to "Clean Sans", "mono" to "Monospace", "rounded" to "Rounded Modern", "serif" to "Serif Editorial").forEach { (key, title) ->
                    FilterChip(selected = fontStyle == key, onClick = { fontStyle = key; prefs.setFontStyle(key); onThemeChanged() }, label = { Text(title) })
                }
            }
            Text("App label size: " + labelSize.toInt() + " sp")
            Slider(value = labelSize, onValueChange = { labelSize = it; prefs.setAppLabelSize(it); onThemeChanged() }, valueRange = 14f..22f)
            Text("Row spacing")
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("compact" to "Compact", "balanced" to "Balanced", "relaxed" to "Relaxed").forEach { (key, title) ->
                    FilterChip(selected = rowSpacing == key, onClick = { rowSpacing = key; prefs.setRowSpacing(key); onThemeChanged() }, label = { Text(title) })
                }
            }
            SettingSwitch("Show app icons", showIcons) { showIcons = it; prefs.setShowAppIcons(it); onThemeChanged() }
            Text("Icon size: " + iconSize.toInt() + " dp")
            Slider(value = iconSize, onValueChange = { iconSize = it; prefs.setIconSize(it); onThemeChanged() }, valueRange = 20f..40f)
            Text("Icon mask")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("original" to "Original", "circle" to "Circle", "squircle" to "Squircle", "monochrome" to "Mono White", "dots" to "Colored Dots").forEach { (key, title) ->
                    FilterChip(selected = iconMask == key, onClick = { iconMask = key; prefs.setIconMask(key); onThemeChanged() }, label = { Text(title) })
                }
            }

            Text("Clock & home layout", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("large" to "Large Left", "outlined" to "Outlined Box", "compact" to "Compact Inline", "hidden" to "Hidden").forEach { (key, title) ->
                    FilterChip(selected = clockStyle == key, onClick = { clockStyle = key; prefs.setClockStyle(key); onThemeChanged() }, label = { Text(title) })
                }
            }
            Text("Clock size")
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("small" to "Small", "medium" to "Medium", "large" to "Large").forEach { (key, title) ->
                    FilterChip(selected = clockScale == key, onClick = { clockScale = key; prefs.setClockScale(key); onThemeChanged() }, label = { Text(title) })
                }
            }
            SettingSwitch("24-hour time format", clock24h) { clock24h = it; prefs.setUse24HourClock(it); onThemeChanged() }
            SettingSwitch("Show date", clockDate) { clockDate = it; prefs.setShowClockDate(it); onThemeChanged() }
            SettingSwitch("Show battery percentage", clockBattery) { clockBattery = it; prefs.setShowClockBattery(it); onThemeChanged() }
            SettingSwitch("Show next alarm", clockAlarm) { clockAlarm = it; prefs.setShowClockAlarm(it); onThemeChanged() }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            SettingSwitch("Auto-open single search match", autoMatch) { autoMatch = it; prefs.setAutoOpenSingleMatch(it) }
            Text("Wallpaper dim: " + (dim * 100).toInt() + "%")
            Slider(value = dim, onValueChange = { dim = it; prefs.setDim(it) }, valueRange = 0f..0.8f)
            SettingSwitch("Monochrome White Icons", monochrome) { monochrome = it; prefs.setMonochromeIcons(it) }
            SettingSwitch("Four-column icon grid", grid) { grid = it; prefs.setGrid(it) }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Favorites & moods", style = MaterialTheme.typography.titleMedium)
            Text("Active profile", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                LauncherPrefs.Mood.values().forEach { item ->
                    FilterChip(selected = mood == item, onClick = { mood = item; prefs.setMood(item) }, label = {
                        Text(when (item) {
                            LauncherPrefs.Mood.FOCUS -> "Focus"
                            LauncherPrefs.Mood.DAILY -> "Daily"
                            LauncherPrefs.Mood.WORK -> "Work"
                        })
                    })
                }
            }
            Text(when (mood) {
                LauncherPrefs.Mood.FOCUS -> "Focus shows up to 4 favorites."
                LauncherPrefs.Mood.DAILY -> "Daily shows up to 8 favorites."
                LauncherPrefs.Mood.WORK -> "Work can show up to 15 favorites."
            }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SettingSwitch("Apply mood's recommended maximum", moodLimit) { moodLimit = it; prefs.setMoodLimitEnabled(it) }
            Text("Favorites list size: " + if (unlimited) "Unlimited" else favoritesLimit.toString())
            Slider(value = favoritesLimit.toFloat(), onValueChange = {
                favoritesLimit = it.toInt().coerceIn(3, 15); prefs.setFavoritesLimit(favoritesLimit)
            }, valueRange = 3f..15f, steps = 11, enabled = !unlimited)
            SettingSwitch("Unlimited favorites", unlimited) { unlimited = it; prefs.setUnlimitedFavorites(it) }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Swipeable header widgets", style = MaterialTheme.typography.titleMedium)
            Text("Clock is always available. Swipe horizontally to move between enabled pages.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            pageLabels.forEach { (key, title) ->
                SettingSwitch(title, key in pages) {
                    pages = if (it) pages + key else pages - key
                    prefs.setEnabledWidgetPages(pages)
                }
            }
            Text("Page order", style = MaterialTheme.typography.labelMedium)
            val visibleOrder = order.filter { it in pages && it != "clock" }
            visibleOrder.forEachIndexed { index, key ->
                val title = pageLabels.firstOrNull { it.first == key }?.second ?: key
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(title, modifier = Modifier.weight(1f))
                    TextButton(enabled = index > 0, onClick = {
                        val list = order.toMutableList()
                        val a = list.indexOf(key); val b = list.indexOf(visibleOrder[index - 1])
                        val tmp = list[a]; list[a] = list[b]; list[b] = tmp
                        order = list; prefs.setWidgetPageOrder(order)
                    }) { Text("↑") }
                    TextButton(enabled = index < visibleOrder.lastIndex, onClick = {
                        val list = order.toMutableList()
                        val a = list.indexOf(key); val b = list.indexOf(visibleOrder[index + 1])
                        val tmp = list[a]; list[a] = list[b]; list[b] = tmp
                        order = list; prefs.setWidgetPageOrder(order)
                    }) { Text("↓") }
                }
            }
            Text("Widget height")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("compact", "medium", "tall").forEach { option ->
                    FilterChip(selected = height == option, onClick = { height = option; prefs.setWidgetHeight(option) }, label = {
                        Text(option.replaceFirstChar { it.uppercase() })
                    })
                }
            }
            Text("Translucent card background: " + (opacity * 100).toInt() + "%")
            Slider(value = opacity, onValueChange = { opacity = it.coerceIn(0f, .4f); prefs.setWidgetCardOpacity(opacity) }, valueRange = 0f..0.4f)
            OutlinedButton(onClick = {
                prefs.resetWidgetSettings()
                pages = prefs.enabledWidgetPages(); order = prefs.widgetPageOrder()
                height = prefs.widgetHeight(); opacity = prefs.widgetCardOpacity()
            }, modifier = Modifier.fillMaxWidth()) { Text("Reset widgets to defaults") }
            OutlinedButton(onClick = onAddWidget, modifier = Modifier.fillMaxWidth()) { Text("Add Android system widget") }

            HorizontalDivider(Modifier.padding(vertical = 12.dp))
            Text("Notification previews", style = MaterialTheme.typography.titleMedium)
            SettingSwitch("Show previews under favorites", notificationPreviews) {
                notificationPreviews = it; prefs.setNotificationPreviews(it)
                if (it && !notificationAccess) openNotificationSettings(context)
            }
            Text(if (notificationAccess) "Notification access: enabled" else "Notification access: not granted",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(onClick = { openNotificationSettings(context); notificationAccess = isNotificationAccessGranted(context) },
                modifier = Modifier.fillMaxWidth()) { Text("Grant notification access") }

            if (hiddenPackages.isNotEmpty()) {
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                Text("Hidden apps", style = MaterialTheme.typography.titleMedium)
                hiddenPackages.sorted().forEach { packageName ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(packageName, modifier = Modifier.weight(1f), maxLines = 1)
                        TextButton(onClick = { onUnhide(packageName) }) { Text("Unhide") }
                    }
                }
            }
            Text("Swipe left app")
            AppChoiceField(value = left, apps = labels, onChange = { left = it; prefs.setShortcuts(left, right) })
            Text("Swipe right app")
            AppChoiceField(value = right, apps = labels, onChange = { right = it; prefs.setShortcuts(left, right) })
            Spacer(Modifier.height(12.dp))
            Button(onClick = onRequestAccessibility, modifier = Modifier.fillMaxWidth()) { Text("Enable lock-screen and notification gestures") }
            OutlinedButton(onClick = {
                backup = prefs.exportJson()
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("LauncherApp backup", backup))
                Toast.makeText(context, "Backup copied to clipboard", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("Copy JSON backup") }
            OutlinedTextField(value = backup, onValueChange = { backup = it }, modifier = Modifier.fillMaxWidth(),
                minLines = 4, label = { Text("Paste backup JSON here to restore") })
            Button(onClick = {
                val ok = prefs.importJson(backup)
                if (ok) {
                    dim = prefs.dim(); accent = prefs.accentPreset(); textTone = prefs.textTone()
                    textShadow = prefs.textShadow(); fontStyle = prefs.fontStyle()
                    labelSize = prefs.appLabelSize(); rowSpacing = prefs.rowSpacing()
                    showIcons = prefs.showAppIcons(); iconSize = prefs.iconSize(); iconMask = prefs.iconMask()
                    clockStyle = prefs.clockStyle(); clockScale = prefs.clockScale()
                    clock24h = prefs.use24HourClock(); clockDate = prefs.showClockDate()
                    clockBattery = prefs.showClockBattery(); clockAlarm = prefs.showClockAlarm()
                    onThemeChanged()
                }
                Toast.makeText(context, if (ok) "Settings restored" else "Invalid backup JSON", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("Restore JSON backup") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingSwitch(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(title, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun isNotificationAccessGranted(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        Toast.makeText(context, "Open Android Settings to grant notification access", Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppChoiceField(value: String, apps: List<String>, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(value = value, onValueChange = onChange, readOnly = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(), label = { Text("App component (empty = none)") })
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("None") }, onClick = { onChange(""); expanded = false })
            apps.forEach { component ->
                DropdownMenuItem(text = { Text(component.substringAfterLast('.')) }, onClick = { onChange(component); expanded = false })
            }
        }
    }
}
