package com.ahsanibnewalid.launcherapp.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ahsanibnewalid.launcherapp.data.LauncherPrefs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LauncherSettingsSheet(
    prefs: LauncherPrefs,
    appComponents: List<String>,
    hiddenPackages: Set<String>,
    onUnhide: (String) -> Unit,
    onClose: () -> Unit,
    onRequestAccessibility: () -> Unit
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
    val labels = remember(appComponents) { appComponents }

    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Text("Launcher settings", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Auto-open single search match")
                Switch(autoMatch, { autoMatch = it; prefs.setAutoOpenSingleMatch(it) })
            }
            Text("Wallpaper dim: ${(dim * 100).toInt()}%")
            Slider(value = dim, onValueChange = { dim = it; prefs.setDim(it) }, valueRange = 0f..0.8f)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Monochrome White Icons")
                Switch(monochrome, { monochrome = it; prefs.setMonochromeIcons(it) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Four-column icon grid")
                Switch(grid, { grid = it; prefs.setGrid(it) })
            }
            HorizontalDivider()
            Text("Notification previews", style = MaterialTheme.typography.titleMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Show previews under favorites", modifier = Modifier.weight(1f))
                Switch(notificationPreviews, {
                    notificationPreviews = it
                    prefs.setNotificationPreviews(it)
                    if (it && !notificationAccess) openNotificationSettings(context)
                })
            }
            Text(
                if (notificationAccess) "Notification access: enabled"
                else "Notification access: not granted",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = { openNotificationSettings(context) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Grant notification access") }
            Spacer(Modifier.height(8.dp))
            if (hiddenPackages.isNotEmpty()) {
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
            Button(onClick = onRequestAccessibility, modifier = Modifier.fillMaxWidth()) {
                Text("Enable lock-screen and notification gestures")
            }
            OutlinedButton(onClick = {
                backup = prefs.exportJson()
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("LauncherApp backup", backup))
                Toast.makeText(context, "Backup copied to clipboard", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("Copy JSON backup") }
            OutlinedTextField(
                value = backup, onValueChange = { backup = it },
                modifier = Modifier.fillMaxWidth(), minLines = 4,
                label = { Text("Paste backup JSON here to restore") }
            )
            Button(onClick = {
                val ok = prefs.importJson(backup)
                Toast.makeText(context, if (ok) "Settings restored" else "Invalid backup JSON", Toast.LENGTH_SHORT).show()
            }, modifier = Modifier.fillMaxWidth()) { Text("Restore JSON backup") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun isNotificationAccessGranted(context: Context): Boolean =
    NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }.onFailure {
        Toast.makeText(context, "Open Android Settings to grant notification access", Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppChoiceField(value: String, apps: List<String>, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = value, onValueChange = onChange, readOnly = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(),
            label = { Text("App component (empty = none)") }
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text("None") }, onClick = { onChange(""); expanded = false })
            apps.forEach { component ->
                DropdownMenuItem(text = { Text(component.substringAfterLast('.')) }, onClick = { onChange(component); expanded = false })
            }
        }
    }
}
