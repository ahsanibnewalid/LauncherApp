package com.ahsanibnewalid.launcherapp

import android.graphics.Typeface
import android.app.AlarmManager
import android.app.ActivityManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.hardware.camera2.CameraManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.StatFs
import android.os.BatteryManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.ahsanibnewalid.launcherapp.data.AppRepository
import com.ahsanibnewalid.launcherapp.data.LauncherAppInfo
import com.ahsanibnewalid.launcherapp.data.LauncherPrefs
import com.ahsanibnewalid.launcherapp.IconPackManager
import com.ahsanibnewalid.launcherapp.ui.LauncherSettingsSheet
import com.ahsanibnewalid.launcherapp.data.LauncherPrefs.Mood
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.exp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun launcherColorScheme(context: Context, prefs: LauncherPrefs): ColorScheme {
    if (prefs.accentPreset() == "wallpaper" && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return dynamicDarkColorScheme(context)
    }
    val accent = when (prefs.accentPreset()) {
        "white" -> Color(0xFFF5F7FA)
        "cyan" -> Color(0xFF35D9FF)
        "amber" -> Color(0xFFFFBD59)
        "lavender" -> Color(0xFFC5A5FF)
        else -> Color(0xFF75F2C2)
    }
    return darkColorScheme(
        primary = accent,
        onPrimary = Color(0xFF07110E),
        secondary = accent.copy(alpha = .82f),
        onSecondary = Color(0xFF07110E),
        tertiary = accent.copy(alpha = .72f),
        background = Color(0xFF090C11),
        surface = Color(0xFF111720),
        onSurface = if (prefs.textTone() == "cream") Color(0xFFFFF1DC) else Color.White,
        onBackground = if (prefs.textTone() == "cream") Color(0xFFFFF1DC) else Color.White
    )
}

class MainActivity : ComponentActivity() {
    private lateinit var repository: AppRepository
    private lateinit var widgetHostHelper: WidgetHostHelper
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        repository = AppRepository(applicationContext).also { it.start() }
        widgetHostHelper = WidgetHostHelper(applicationContext)
        setContent {
            val themePrefs = remember { LauncherPrefs(applicationContext) }
            var themeRevision by remember { mutableIntStateOf(0) }
            val scheme = remember(themeRevision) { launcherColorScheme(applicationContext, themePrefs) }
            MaterialTheme(colorScheme = scheme) {
                LauncherScreen(repository, widgetHostHelper, onThemeChanged = { themeRevision++ })
            }
        }
    }
    override fun onStart() { super.onStart(); if (::widgetHostHelper.isInitialized) widgetHostHelper.startListening() }
    override fun onStop() { if (::widgetHostHelper.isInitialized) widgetHostHelper.stopListening(); super.onStop() }
    override fun onDestroy() {
        if (::repository.isInitialized) repository.close()
        super.onDestroy()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherScreen(repository: AppRepository, widgetHostHelper: WidgetHostHelper, onThemeChanged: () -> Unit) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val apps by repository.apps.collectAsState()
    val prefs = remember { LauncherPrefs(context) }
    val accentColor = MaterialTheme.colorScheme.primary
    val primaryText = if (prefs.textTone() == "cream") Color(0xFFFFF1DC) else Color.White
    val labelFont = when (prefs.fontStyle()) { "mono" -> FontFamily.Monospace; "serif" -> FontFamily.Serif; "rounded" -> FontFamily(Typeface.create("sans-serif-rounded", Typeface.NORMAL)); else -> FontFamily.Default }
    val shadowBlur = when (prefs.textShadow()) { "off" -> 0f; "strong" -> 6f; else -> 3f }
    val rowVerticalPadding = when (prefs.rowSpacing()) { "compact" -> 6.dp; "relaxed" -> 16.dp; else -> 11.dp }
    var refreshWidgetCounter by remember { mutableIntStateOf(0) }
    val widgetPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val id = widgetHostHelper.acceptPickerResult(result.resultCode, result.data)
        if (id == null && result.data != null) result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)?.takeIf { it >= 0 }?.let(widgetHostHelper::removeWidget)
        else if (id != null) widgetHostHelper.configurationIntent(id)?.let { context.startActivity(it) }
        refreshWidgetCounter++
    }
    var drawerOpen by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var renameTarget by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var renameText by remember { mutableStateOf("") }
    var popupTarget by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var folderEditorTarget by remember { mutableStateOf<LauncherAppInfo?>(null) }
    var folderSelection by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pendingSection by remember { mutableStateOf("") }
    val notificationPreviews by LauncherNotificationService.previews.collectAsState()
    var refreshVersion by remember { mutableIntStateOf(0) }
    val popupFolders = remember(refreshVersion) { prefs.popupFolders() }
    val pinned = remember(refreshVersion) { prefs.effectivePins() }
    val hidden = remember(refreshVersion) { prefs.hidden() }
    val labels = remember(refreshVersion) { prefs.labels() }
    val visibleApps = remember(apps, hidden) { apps.filterNot { it.packageName in hidden } }
    val appMap = remember(apps) { apps.associateBy { it.componentName.flattenToString() } }
    val favorites = pinned.mapNotNull { appMap[it] }
    val monochromeIcons = remember(refreshVersion) { prefs.monochromeIcons() }
    var lastAutoLaunch by remember { mutableStateOf("") }
    var selectedMoodDialog by remember { mutableStateOf(false) }
    var updateAvailable by remember { mutableStateOf<LauncherRelease?>(null) }
    var updateDownloadId by remember { mutableStateOf<Long?>(null) }
    var updateProgress by remember { mutableIntStateOf(0) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var updateCheckRequest by remember { mutableIntStateOf(0) }

    fun refreshPrefs() { refreshVersion++ }
    fun closeDrawer() {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
        query = ""
        drawerOpen = false
    }
    fun launch(app: LauncherAppInfo) {
        closeDrawer()
        try { context.startActivity(repository.getLaunchIntent(app)) }
        catch (_: ActivityNotFoundException) { Toast.makeText(context, "App is unavailable", Toast.LENGTH_SHORT).show(); repository.refreshNow() }
        catch (_: SecurityException) { Toast.makeText(context, "Unable to open app", Toast.LENGTH_SHORT).show() }
    }
    fun launchComponent(flat: String) {
        val app = appMap[flat]
        if (app != null) launch(app)
        else Toast.makeText(context, "Choose a valid installed app in Settings", Toast.LENGTH_SHORT).show()
    }
    fun togglePin(app: LauncherAppInfo) {
        val key = app.componentName.flattenToString()
        val list = prefs.effectivePins().toMutableList()
        if (key in list) list.remove(key)
        else {
            val max = if (prefs.unlimitedFavorites()) Int.MAX_VALUE else prefs.favoritesLimit()
            if (list.size < max) list.add(key)
            else { Toast.makeText(context, "Favorites limit reached. Increase it in Settings.", Toast.LENGTH_SHORT).show(); return }
        }
        prefs.setMoodPins(prefs.mood(), list)
        prefs.setPinned(list)
        refreshPrefs()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    fun hideApp(app: LauncherAppInfo) {
        prefs.setHidden(prefs.hidden() + app.packageName)
        prefs.setPinned(prefs.pinned().filterNot { it.startsWith(app.packageName + "/") })
        refreshPrefs()
        Toast.makeText(context, "App hidden. Unhide it in Settings.", Toast.LENGTH_SHORT).show()
    }
    fun openAppInfo(app: LauncherAppInfo) {
        runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + app.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
    fun uninstall(app: LauncherAppInfo) {
        runCatching { DeepIntegrationEngine.uninstallApp(context, app.packageName) }
    }

    BackHandler(enabled = true) { if (drawerOpen) closeDrawer() }
    LaunchedEffect(Unit) {
        updateAvailable = runCatching { LauncherUpdater.checkLatest(context) }.getOrNull()
    }
    LaunchedEffect(updateCheckRequest) {
        if (updateCheckRequest > 0) {
            updateError = null
            updateAvailable = runCatching { LauncherUpdater.checkLatest(context, force = true) }
                .onFailure { updateError = "Unable to check for updates. Check your internet connection." }
                .getOrNull()
            if (updateAvailable == null && updateError == null) updateError = "You're already using the latest version."
        }
    }
    LaunchedEffect(updateDownloadId) {
        val id = updateDownloadId ?: return@LaunchedEffect
        while (true) {
            val status = LauncherUpdater.downloadStatus(context, id)
            if (status == null) {
                updateError = "Download could not be found. Please try again."
                updateDownloadId = null
                break
            }
            updateProgress = status.second
            when (status.first) {
                android.app.DownloadManager.STATUS_SUCCESSFUL -> {
                    updateDownloadId = null
                    LauncherUpdater.install(context, id)
                    break
                }
                android.app.DownloadManager.STATUS_FAILED -> {
                    updateError = "Download failed. Please try again."
                    updateDownloadId = null
                    break
                }
            }
            delay(700)
        }
    }
    LaunchedEffect(apps) {
        if (apps.isNotEmpty()) {
            val installed = apps.mapTo(mutableSetOf()) { it.componentName.flattenToString() }
            val cleaned = prefs.pinned().filter { it in installed }
            if (cleaned != prefs.pinned()) prefs.setPinned(cleaned)
            Mood.values().forEach { mood ->
                val current = prefs.moodPins(mood)
                if (current.isNotEmpty()) prefs.setMoodPins(mood, current.filter { it in installed })
            }
        }
    }
    LaunchedEffect(drawerOpen) {
        if (drawerOpen) {
            delay(150)
            focusManager.clearFocus()
        }
    }
    // Filtering is keyed to app data, search text and hidden packages—not scroll frames.
    val filtered = remember(apps, query, hidden) {
        val notHidden = apps.filterNot { it.packageName in hidden }
        if (query.isBlank()) notHidden
        else notHidden.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }
    }
    LaunchedEffect(query, drawerOpen, prefs.autoOpenSingleMatch(), filtered.size) {
        if (drawerOpen && prefs.autoOpenSingleMatch() && query.isNotBlank() && filtered.size == 1) {
            val token = query + "|" + filtered.first().componentName.flattenToString()
            if (lastAutoLaunch != token) {
                lastAutoLaunch = token
                delay(500)
                if (drawerOpen && filtered.size == 1 && query.isNotBlank()) launch(filtered.first())
            }
        } else lastAutoLaunch = ""
    }

    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(drawerOpen) {
                if (!drawerOpen) {
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        var totalY = 0f
                        var totalX = 0f
                        var ended = false
                        while (!ended) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            val delta = change.position - change.previousPosition
                            totalY += delta.y
                            totalX += delta.x
                            ended = !change.pressed
                        }
                        val density = this@pointerInput
                        if (totalY < -density.size.height * 0.12f && kotlin.math.abs(totalY) > kotlin.math.abs(totalX) * 1.15f) {
                            drawerOpen = true
                        }
                    }
                }
            }
    ) {
        if (!drawerOpen) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 22.dp).padding(top = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text("⚙", color = Color.White, fontSize = 22.sp, modifier = Modifier.clickable { settingsOpen = true }.padding(10.dp))
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .pointerInput(apps, favorites) {
                            var dx = 0f
                            var dy = 0f
                            detectDragGestures(
                                onDrag = { change, amount ->
                                    dx += amount.x
                                    dy += amount.y
                                    if (kotlin.math.abs(dy) > kotlin.math.abs(dx)) change.consume()
                                },
                                onDragEnd = {
                                    when {
                                        dy < -55f -> drawerOpen = true
                                        dy > 65f -> if (!LockScreenAccessibilityService.notifications()) requestAccessibility(context)
                                        dx < -65f -> launchComponent(prefs.leftShortcut())
                                        dx > 65f -> launchComponent(prefs.rightShortcut())
                                    }
                                    dx = 0f
                                    dy = 0f
                                },
                                onDragCancel = { dx = 0f; dy = 0f }
                            )
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                if (!LockScreenAccessibilityService.lock()) requestAccessibility(context)
                            })
                        }
                ) {
                    HeaderWidgetPager(
                        prefs = prefs,
                        helper = widgetHostHelper,
                        widgetCounter = refreshWidgetCounter,
                        onClock = { openClock(context) },
                        onDate = { openCalendar(context) },
                        onLongPress = { selectedMoodDialog = true }
                    )
                }
                Spacer(Modifier.height(20.dp))
                val favoritesListState = rememberLazyListState()
                val favoritesTopPull = rememberTopPullConnection(favoritesListState) {
                    if (!LockScreenAccessibilityService.notifications()) requestAccessibility(context)
                }
                LazyColumn(
                    state = favoritesListState,
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(start = 28.dp, end = 12.dp)
                        .nestedScroll(favoritesTopPull),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(favorites, key = { it.packageName }, contentType = { "app_row" }) { app ->
                        val key = app.componentName.flattenToString()
                        val favoriteClick = remember(app) { { launch(app) } }
                        val favoriteLongClick = remember(app) { { selected = app } }
                        val preview = if (prefs.notificationPreviews()) notificationPreviews[app.packageName] else null
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .pointerInput(app, preview) {
                                        var drag = 0f
                                        detectHorizontalDragGestures(
                                            onHorizontalDrag = { change, amount -> drag += amount; change.consume() },
                                            onDragEnd = {
                                                when {
                                                    drag > 48f -> popupTarget = app
                                                    drag < -48f && preview != null -> LauncherNotificationService.dismiss(app.packageName)
                                                }
                                                drag = 0f
                                            },
                                            onDragCancel = { drag = 0f }
                                        )
                                    }
                                    .combinedClickable(onClick = favoriteClick, onLongClick = favoriteLongClick)
                                    .padding(vertical = rowVerticalPadding),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (prefs.showAppIcons()) {
                                    AppIconImage(app, repository, 27, monochromeIcons)
                                    Spacer(Modifier.width(16.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(labels[key] ?: app.label, color = primaryText, fontSize = prefs.appLabelSize().sp, fontFamily = labelFont,
                                        fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = androidx.compose.ui.text.TextStyle(shadow = if (shadowBlur > 0f) Shadow(Color.Black.copy(alpha = if (prefs.textShadow() == "strong") .9f else .55f), Offset(0f, 1.5f), shadowBlur) else Shadow(Color.Transparent, Offset.Zero, 0f)))
                                    if (preview != null) Text(preview.displayText, color = Color.White.copy(alpha = .58f),
                                        fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (app != favorites.lastOrNull()) Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.White.copy(alpha = 0.12f)))
                        }
                    }
                    if (favorites.isEmpty()) item {
                        Text("Open the app drawer and long-press an app to pin it", color = Color.White.copy(alpha = .72f), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Swipe up for apps · Swipe down for notifications", color = Color.White.copy(alpha = 0.48f), fontSize = 11.sp)
                Text("Check for updates", color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), fontSize = 11.sp,
                    modifier = Modifier.clickable { updateCheckRequest++ }.padding(top = 7.dp))
                Spacer(Modifier.height(18.dp))
            }
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = if (drawerOpen) 0f else prefs.dim().coerceIn(0f, .85f)))) {}
        if (!drawerOpen) {
            AlphabetIndexBar(
                apps = visibleApps,
                repository = repository,
                monochrome = monochromeIcons,
                accent = accentColor,
                textColor = primaryText,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp, top = 48.dp, bottom = 48.dp),
                onLaunch = ::launch,
                onSelect = { entry ->
                    when (entry) {
                        "☆" -> { drawerOpen = false; pendingSection = "" }
                        "○" -> { pendingSection = ""; drawerOpen = true }
                        else -> { pendingSection = entry; drawerOpen = true }
                    }
                }
            )
        }
        AnimatedVisibility(visible = drawerOpen, modifier = Modifier.fillMaxSize()) {
            DrawerContent(
                apps = filtered, prefs = prefs, repository = repository, query = query,
                onQuery = { query = it },
                onLaunch = ::launch,
                onLongPress = { selected = it },
                labelOverrides = labels,
                grid = prefs.grid(),
                monochromeIcons = monochromeIcons,
                initialSection = pendingSection,
                onClose = { pendingSection = ""; closeDrawer() }
            )
        }
        if (updateAvailable != null || updateDownloadId != null || updateError != null) {
            AlertDialog(
                onDismissRequest = { if (updateDownloadId == null) { updateAvailable = null; updateError = null } },
                title = { Text(if (updateDownloadId != null) "Downloading update" else if (updateAvailable != null) "Update available" else "LauncherApp updates") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        updateAvailable?.let { release ->
                            Text("Version ${release.versionName} is ready to install.")
                            if (release.notes.isNotBlank()) Text(release.notes, maxLines = 8, overflow = TextOverflow.Ellipsis)
                        }
                        if (updateDownloadId != null) {
                            LinearProgressIndicator(progress = { updateProgress / 100f }, modifier = Modifier.fillMaxWidth())
                            Text("$updateProgress% downloaded")
                        }
                        updateError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    }
                },
                confirmButton = {
                    if (updateDownloadId == null && updateAvailable != null) {
                        TextButton(onClick = {
                            updateError = null
                            updateDownloadId = runCatching { LauncherUpdater.enqueueDownload(context, updateAvailable!!) }
                                .onFailure { updateError = "Unable to start the download." }.getOrNull()
                        }) { Text("Download and install") }
                    } else if (updateDownloadId == null) {
                        TextButton(onClick = { updateError = null; updateCheckRequest++ }) { Text("Check again") }
                    }
                },
                dismissButton = {
                    if (updateDownloadId == null) TextButton(onClick = { updateAvailable = null; updateError = null }) { Text("Later") }
                }
            )
        }
        if (settingsOpen) {
            LauncherSettingsSheet(
                prefs = prefs,
                appComponents = apps.map { it.componentName.flattenToString() },
                hiddenPackages = prefs.hidden(),
                onUnhide = { packageName -> prefs.setHidden(prefs.hidden() - packageName); refreshPrefs() },
                onClose = { settingsOpen = false; refreshPrefs() },
                onRequestAccessibility = { requestAccessibility(context) },
                onAddWidget = {
                    val id = widgetHostHelper.allocateWidgetId()
                    widgetPicker.launch(widgetHostHelper.pickerIntent(id))
                },
                onThemeChanged = onThemeChanged
            )
        }
        if (selectedMoodDialog) {
            AlertDialog(
                onDismissRequest = { selectedMoodDialog = false },
                title = { Text("Choose mood profile") },
                text = { Column {
                    Mood.values().forEach { mood ->
                        TextButton(onClick = { prefs.setMood(mood); refreshPrefs(); selectedMoodDialog = false }, modifier = Modifier.fillMaxWidth()) {
                            Text(when (mood) { Mood.FOCUS -> "Focus Mode · top 4"; Mood.DAILY -> "Daily Mode · top 8"; Mood.WORK -> "All-Access / Work · up to 15" })
                        }
                    }
                } },
                confirmButton = { TextButton(onClick = { selectedMoodDialog = false }) { Text("Close") } }
            )
        }
        selected?.let { app ->
            AppActionsDialog(
                app = app,
                pinned = app.componentName.flattenToString() in prefs.effectivePins(),
                onDismiss = { selected = null },
                onPin = { togglePin(app); selected = null },
                onRename = { renameTarget = app; renameText = labels[app.componentName.flattenToString()] ?: app.label; selected = null },
                onHide = { hideApp(app); selected = null },
                onInfo = { openAppInfo(app); selected = null },
                canUninstall = DeepIntegrationEngine.isRemovable(context, app.packageName),
                onUninstall = { if (DeepIntegrationEngine.isRemovable(context, app.packageName)) uninstall(app); selected = null },
                onEditFolder = {
                    folderSelection = prefs.popupFolders()[app.componentName.flattenToString()]?.toSet() ?: emptySet()
                    folderEditorTarget = app
                    selected = null
                }
            )
        }
        popupTarget?.let { favorite ->
            val folderApps = (popupFolders[favorite.componentName.flattenToString()] ?: emptyList()).mapNotNull { appMap[it] }
            Dialog(onDismissRequest = { popupTarget = null }) {
                Surface(shape = RoundedCornerShape(22.dp), color = Color(0xF21B2029), tonalElevation = 8.dp) {
                    Column(Modifier.fillMaxWidth().padding(18.dp)) {
                        Text(labels[favorite.componentName.flattenToString()] ?: favorite.label, color = Color.White, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(8.dp))
                        if (folderApps.isEmpty()) Text("No apps in this folder yet. Long-press the favorite and choose Edit Pop-Up Folder.", color = Color.White.copy(alpha = .65f), fontSize = 13.sp)
                        folderApps.forEach { child ->
                            Row(Modifier.fillMaxWidth().clickable { popupTarget = null; launch(child) }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AppIconImage(child, repository, 30, monochromeIcons)
                                Spacer(Modifier.width(12.dp))
                                Text(labels[child.componentName.flattenToString()] ?: child.label, color = Color.White)
                            }
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = .12f))
                        TextButton(onClick = { popupTarget = null; openAppInfo(favorite) }) { Text("App Info") }
                        TextButton(onClick = { popupTarget = null; renameTarget = favorite; renameText = labels[favorite.componentName.flattenToString()] ?: favorite.label }) { Text("Rename") }
                        TextButton(onClick = { popupTarget = null; hideApp(favorite) }) { Text("Hide") }
                        TextButton(onClick = { popupTarget = null; togglePin(favorite) }) { Text("Unpin") }
                        if (DeepIntegrationEngine.isRemovable(context, favorite.packageName)) TextButton(onClick = { popupTarget = null; uninstall(favorite) }) { Text("Uninstall") }
                        TextButton(onClick = {
                            folderSelection = prefs.popupFolders()[favorite.componentName.flattenToString()]?.toSet() ?: emptySet()
                            folderEditorTarget = favorite
                            popupTarget = null
                        }) { Text("Edit Pop-Up Folder") }
                    }
                }
            }
        }
        folderEditorTarget?.let { favorite ->
            AlertDialog(
                onDismissRequest = { folderEditorTarget = null },
                title = { Text("Edit Pop-Up Folder") },
                text = {
                    LazyColumn(Modifier.heightIn(max = 360.dp)) {
                        items(apps.filterNot { it.componentName == favorite.componentName }, key = { it.packageName }, contentType = { "app_item" }) { child ->
                            val childKey = child.componentName.flattenToString()
                            val toggleChild = remember(childKey) {
                                { folderSelection = if (childKey in folderSelection) folderSelection - childKey else folderSelection + childKey }
                            }
                            Row(Modifier.fillMaxWidth().clickable(onClick = toggleChild), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = childKey in folderSelection, onCheckedChange = {
                                    folderSelection = if (it) folderSelection + childKey else folderSelection - childKey
                                })
                                Text(child.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        prefs.setPopupFolder(favorite.componentName.flattenToString(), folderSelection.toList())
                        folderEditorTarget = null
                        refreshPrefs()
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { folderEditorTarget = null }) { Text("Cancel") } }
            )
        }
        renameTarget?.let { app ->
            AlertDialog(
                onDismissRequest = { renameTarget = null },
                title = { Text("Rename app") },
                text = { OutlinedTextField(value = renameText, onValueChange = { renameText = it }, singleLine = true) },
                confirmButton = {
                    TextButton(onClick = {
                        prefs.setLabel(app.componentName.flattenToString(), renameText.trim().takeIf { it.isNotEmpty() })
                        renameTarget = null; refreshPrefs()
                    }) { Text("Save") }
                },
                dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlphabetIndexBar(
    apps: List<LauncherAppInfo>,
    repository: AppRepository,
    monochrome: Boolean,
    accent: Color = Color(0xFF75F2C2),
    textColor: Color = Color.White,
    modifier: Modifier = Modifier,
    onSelect: (String) -> Unit,
    onLaunch: (LauncherAppInfo) -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val entries = remember(apps) {
        listOf("☆") + apps.mapNotNull { it.label.firstOrNull()?.uppercaseChar()?.toString() }
            .filter { it.length == 1 && it[0] in 'A'..'Z' }.distinct().sorted() + "○"
    }
    var active by remember { mutableIntStateOf(-1) }
    var previewY by remember { mutableFloatStateOf(0f) }
    var anchorY by remember { mutableFloatStateOf(0f) }
    val activeLetter = entries.getOrNull(active).orEmpty()
    val suggestions = remember(apps, activeLetter) {
        if (activeLetter.length == 1 && activeLetter[0] in 'A'..'Z') apps
            .filter { it.label.startsWith(activeLetter, ignoreCase = true) }
            .sortedBy { it.label.lowercase(Locale.getDefault()) } else emptyList()
    }
    BoxWithConstraints(
        modifier = modifier.width(48.dp).fillMaxHeight().pointerInput(entries, apps) {
            var dragX = 0f
            fun update(y: Float) {
                val next = ((y / size.height.coerceAtLeast(1) * entries.size).toInt()).coerceIn(0, entries.lastIndex)
                if (next != active) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                active = next
                previewY = y
            }
            detectDragGestures(
                onDragStart = { offset -> dragX = 0f; anchorY = offset.y; update(offset.y) },
                onDrag = { change, amount ->
                    dragX += amount.x
                    previewY = change.position.y
                    if (dragX > -40.dp.toPx()) update(change.position.y)
                    change.consume()
                },
                onDragEnd = {
                    val entry = entries.getOrNull(active)
                    if (entry != null) {
                        if (dragX < -40.dp.toPx() && entry.length == 1 && entry[0] in 'A'..'Z') {
                            val matches = apps.filter { it.label.startsWith(entry, ignoreCase = true) }
                                .sortedBy { it.label.lowercase(Locale.getDefault()) }
                            if (matches.isNotEmpty()) {
                                val rowHeight = 42.dp.toPx()
                                val cardHeight = minOf(matches.size, 5) * rowHeight
                                val top = (anchorY - 60.dp.toPx()).coerceIn(0f, (size.height - cardHeight).coerceAtLeast(0f))
                                val index = ((previewY - top) / rowHeight).toInt().coerceIn(0, minOf(matches.lastIndex, 4))
                                onLaunch(matches[index])
                            } else onSelect(entry)
                        } else onSelect(entry)
                    }
                    active = -1
                },
                onDragCancel = { active = -1 }
            )
        }
    ) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
            entries.forEachIndexed { index, entry ->
                val distance = if (active < 0) 99 else abs(index - active)
                val wave = if (active < 0) 0f else 48f * exp(-(distance * distance) / (2f * 2.1f * 2.1f))
                val offset by animateDpAsState(targetValue = (-wave).dp, label = "wide-alphabet-wave")
                Text(entry, color = if (index == active) accent else textColor.copy(alpha = .72f),
                    fontSize = if (distance == 0) 18.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.offset(x = offset))
            }
        }
        if (active >= 0) {
            val bubbleY = with(density) { (previewY - 22.dp.toPx()).toDp().coerceIn(0.dp, (maxHeight - 48.dp).coerceAtLeast(0.dp)) }
            Box(Modifier.align(Alignment.TopCenter).offset(x = (-70).dp, y = bubbleY)
                .clip(RoundedCornerShape(18.dp)).background(Color(0xE6262C37)).padding(horizontal = 17.dp, vertical = 10.dp)) {
                Text(activeLetter, color = accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            if (suggestions.isNotEmpty()) {
                val cardHeight = (minOf(suggestions.size, 5) * 42).dp
                val cardTop = with(density) {
                    (anchorY - 60.dp.toPx()).toDp().coerceIn(0.dp, (maxHeight - cardHeight).coerceAtLeast(0.dp))
                }
                Surface(Modifier.align(Alignment.TopCenter).offset(x = (-224).dp, y = cardTop)
                    .width(190.dp).heightIn(max = 210.dp), shape = RoundedCornerShape(16.dp),
                    color = Color(0xE91B2029), tonalElevation = 6.dp) {
                    LazyColumn(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        items(suggestions, key = { it.packageName }, contentType = { "app_row" }) { app ->
                            val launchSuggestion = remember(app, onLaunch) { { onLaunch(app) } }
                            Row(Modifier.fillMaxWidth().clickable(onClick = launchSuggestion).padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                AppIconImage(app, repository, 25, monochrome)
                                Spacer(Modifier.width(9.dp))
                                Text(app.label, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeaderWidgetPager(
    prefs: LauncherPrefs,
    helper: WidgetHostHelper,
    widgetCounter: Int,
    onClock: () -> Unit,
    onDate: () -> Unit,
    onLongPress: () -> Unit
) {
    val enabled = prefs.enabledWidgetPages()
    val order = prefs.widgetPageOrder()
    val pageKeys = remember(enabled, order, widgetCounter) {
        listOf("clock") + order.filter { it != "clock" && it in enabled && it in setOf("media", "utilities", "scratchpad", "android") }.distinct()
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageKeys.size })
    val normalHeight = when (prefs.widgetHeight()) { "compact" -> 142.dp; "tall" -> 244.dp; else -> 190.dp }
    val height = if (prefs.clockStyle() == "hidden" && pagerState.currentPage == 0) 36.dp else normalHeight
    val cardColor = Color.White.copy(alpha = prefs.widgetCardOpacity())
    Column(Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(height), pageSpacing = 10.dp, key = { pageKeys[it] }) { page ->
            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).background(cardColor)
                .combinedClickable(onClick = {}, onLongClick = onLongPress).padding(16.dp)) {
                when (pageKeys[page]) {
                    "clock" -> ClockWidget(prefs, onClock, onDate, Modifier.fillMaxWidth().align(Alignment.CenterStart))
                    "media" -> MediaWidget()
                    "utilities" -> QuickUtilitiesWidget()
                    "scratchpad" -> ScratchpadWidget(prefs)
                    "android" -> AndroidWidgetsPage(helper, widgetCounter)
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            pageKeys.indices.forEach { index ->
                Box(Modifier.padding(horizontal = 3.dp).size(if (pagerState.currentPage == index) 7.dp else 5.dp)
                    .clip(CircleShape).background(if (pagerState.currentPage == index) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = .35f)))
            }
        }
    }
}

@Composable
private fun MediaControllerWidget() {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            controller = runCatching {
                val manager = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
                manager.getActiveSessions(ComponentName(context, LauncherNotificationService::class.java)).firstOrNull()
            }.getOrNull()
            refresh++
            delay(1800)
        }
    }
    val active = remember(controller, refresh) { controller }
    val title = active?.metadata?.getString(android.media.MediaMetadata.METADATA_KEY_TITLE) ?: "No active media"
    val artist = active?.metadata?.getString(android.media.MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
    val playing = active?.playbackState?.state == PlaybackState.STATE_PLAYING
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("NOW PLAYING", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(artist.ifBlank { "Connect a media session" }, color = Color.White.copy(alpha = .65f), fontSize = 12.sp, maxLines = 1)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("◀", color = Color.White, fontSize = 22.sp, modifier = Modifier.clickable { runCatching { active?.transportControls?.skipToPrevious() } })
            Text(if (playing) "Ⅱ" else "▶", color = Color.White, fontSize = 25.sp, modifier = Modifier.clickable {
                runCatching { if (playing) active?.transportControls?.pause() else active?.transportControls?.play() }
            })
            Text("▶|", color = Color.White, fontSize = 22.sp, modifier = Modifier.clickable { runCatching { active?.transportControls?.skipToNext() } })
        }
    }
}

@Composable
private fun QuickUtilitiesWidget() {
    val context = LocalContext.current
    val camera = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    var torchOn by remember { mutableStateOf(false) }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val id = runCatching { camera.cameraIdList.firstOrNull {
                camera.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } }.getOrNull()
            if (id != null) runCatching { camera.setTorchMode(id, !torchOn); torchOn = !torchOn }
        }
    }
    val memory = remember {
        val info = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(info)
        val used = (info.totalMem - info.availMem).coerceAtLeast(0) / (1024L * 1024L)
        val total = info.totalMem / (1024L * 1024L)
        "$used / $total MB RAM"
    }
    val storage = remember {
        val stat = StatFs(android.os.Environment.getDataDirectory().absolutePath)
        val total = stat.totalBytes / (1024L * 1024L * 1024L)
        val free = stat.availableBytes / (1024L * 1024L * 1024L)
        (total - free).coerceAtLeast(0).toString() + " / " + total + " GB storage"
    }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        Text("QUICK UTILITIES", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            UtilityAction("Flashlight", if (torchOn) "On" else "Off", Modifier.weight(1f)) {
                if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    val id = runCatching { camera.cameraIdList.firstOrNull {
                        camera.getCameraCharacteristics(it).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                    } }.getOrNull()
                    if (id != null) runCatching { camera.setTorchMode(id, !torchOn); torchOn = !torchOn }
                } else cameraPermission.launch(android.Manifest.permission.CAMERA)
            }
            UtilityAction("Wi-Fi", "Settings", Modifier.weight(1f)) { runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS)) } }
            UtilityAction("Bluetooth", "Settings", Modifier.weight(1f)) { runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) } }
        }
        Spacer(Modifier.height(9.dp))
        Text(memory, color = Color.White.copy(alpha = .82f), fontSize = 11.sp)
        Text(storage, color = Color.White.copy(alpha = .62f), fontSize = 11.sp)
    }
}

@Composable
private fun UtilityAction(title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .09f))
        .clickable(onClick = onClick).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Text(subtitle, color = Color.White.copy(alpha = .55f), fontSize = 9.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScratchpadWidget(prefs: LauncherPrefs) {
    val tasks = remember(prefs) { mutableStateListOf<String>().apply { addAll(prefs.scratchpadItems()) } }
    var draft by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        Text("SCRATCHPAD", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f),
                singleLine = true, placeholder = { Text("Add a quick task", fontSize = 12.sp) })
            TextButton(onClick = {
                val value = draft.trim()
                if (value.isNotEmpty() && tasks.size < 30) {
                    tasks.add(value); prefs.setScratchpadItems(tasks.toList()); draft = ""
                }
            }) { Text("Add") }
        }
        tasks.take(3).forEachIndexed { index, task ->
            val done = task.startsWith("[x] ")
            val label = if (done) task.removePrefix("[x] ") else task
            Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = done, onCheckedChange = { checked ->
                    tasks[index] = if (checked) "[x] " + label else label
                    prefs.setScratchpadItems(tasks.toList())
                })
                Text(label, color = Color.White.copy(alpha = if (done) .45f else .9f), fontSize = 12.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).combinedClickable(
                        onClick = {
                            tasks[index] = if (done) label else "[x] " + label
                            prefs.setScratchpadItems(tasks.toList())
                        },
                        onLongClick = { tasks.removeAt(index); prefs.setScratchpadItems(tasks.toList()) }
                    ))
            }
        }
        if (tasks.isEmpty()) Text("Your quick notes stay on this device.", color = Color.White.copy(alpha = .5f), fontSize = 11.sp)
    }
}

@Composable
private fun AndroidWidgetsPage(helper: WidgetHostHelper, widgetCounter: Int) {
    val ids = remember(widgetCounter) { helper.widgetIds() }
    if (ids.isEmpty()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            Text("ANDROID WIDGETS", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            Text("Add third-party widgets from Launcher Settings.", color = Color.White, fontSize = 14.sp)
        }
    } else {
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(ids, key = { it }, contentType = { "android_widget" }) { id ->
                HostedAndroidWidget(helper, id, Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 230.dp))
            }
        }
    }
}

private fun requestAccessibility(context: Context) {
    Toast.makeText(context, "Enable LauncherApp gestures in Accessibility settings", Toast.LENGTH_LONG).show()
    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

private fun openClock(context: Context) {
    val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(intent) }
    catch (_: Exception) {
        val fallback = context.packageManager.getLaunchIntentForPackage("com.sec.android.app.clockpackage")
            ?: context.packageManager.getLaunchIntentForPackage("com.google.android.deskclock")
        if (fallback != null) context.startActivity(fallback) else Toast.makeText(context, "No Clock app found", Toast.LENGTH_SHORT).show()
    }
}

private fun openCalendar(context: Context) {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(intent) }
    catch (_: Exception) { Toast.makeText(context, "No Calendar app found", Toast.LENGTH_SHORT).show() }
}

@Composable
private fun ClockWidget(prefs: LauncherPrefs, onClock: () -> Unit, onDate: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { now = System.currentTimeMillis(); delay(30_000) } }
    val time = remember(now, prefs.use24HourClock()) { SimpleDateFormat(if (prefs.use24HourClock()) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(now)) }
    val date = remember(now) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(now)) }
    val battery = remember(now) {
        (context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 }
    }
    val alarm = remember(now) {
        runCatching { (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).nextAlarmClock?.triggerTime }
            .getOrNull()?.let { SimpleDateFormat(if (prefs.use24HourClock()) "HH:mm" else "h:mm a", Locale.getDefault()).format(Date(it)) }
    }
    val scale = when (prefs.clockScale()) { "small" -> .72f; "medium" -> .86f; else -> 1f }
    val clockSize = (48f * scale).sp
    val clockTextColor = if (prefs.textTone() == "cream") Color(0xFFFFF1DC) else Color.White
    val clockFont = when (prefs.fontStyle()) { "mono" -> FontFamily.Monospace; "serif" -> FontFamily.Serif; "rounded" -> FontFamily(Typeface.create("sans-serif-rounded", Typeface.NORMAL)); else -> FontFamily.Default }
    if (prefs.clockStyle() != "hidden") {
        Column(modifier = modifier, horizontalAlignment = if (prefs.clockStyle() == "outlined") Alignment.CenterHorizontally else Alignment.Start) {
            when (prefs.clockStyle()) {
                "compact" -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(time, color = MaterialTheme.colorScheme.primary, fontSize = clockSize, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onClock))
                    if (prefs.showClockDate()) Text("  ·  $date", color = Color.White.copy(alpha = .7f), fontSize = 12.sp, modifier = Modifier.clickable(onClick = onDate))
                }
                "outlined" -> Surface(shape = RoundedCornerShape(16.dp), color = Color.Transparent, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(time, color = clockTextColor, fontFamily = clockFont, fontSize = clockSize, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onClock))
                        if (prefs.showClockDate()) Text(date, color = Color.White.copy(alpha = .72f), fontSize = 13.sp, modifier = Modifier.clickable(onClick = onDate))
                    }
                }
                else -> {
                    Text(time, color = clockTextColor, fontFamily = clockFont, fontSize = clockSize, lineHeight = (52f * scale).sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable(onClick = onClock))
                    if (prefs.showClockDate()) Text(date, color = Color.White.copy(alpha = .72f), fontSize = 14.sp, modifier = Modifier.clickable(onClick = onDate))
                }
            }
            val details = listOfNotNull(
                battery?.takeIf { prefs.showClockBattery() }?.let { "$it% battery" },
                alarm?.takeIf { prefs.showClockAlarm() }?.let { "Alarm $it" }
            ).joinToString("  ·  ")
            if (details.isNotBlank()) Text(details, color = Color.White.copy(alpha = .48f), fontSize = 11.sp)
        }
    }
}
/**
 * The list child gets first refusal on every scroll delta. This connection only
 * handles the unconsumed downward drag when the list is already at its top.
 */
@Composable
private fun rememberTopPullConnection(
    listState: LazyListState,
    onTriggered: () -> Unit
): NestedScrollConnection {
    val density = LocalDensity.current
    val thresholdPx = with(density) { 72.dp.toPx() }
    val latestOnTriggered by rememberUpdatedState(onTriggered)

    return remember(listState, thresholdPx) {
        object : NestedScrollConnection {
            private var accumulated = 0f
            private var triggered = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                Offset.Zero

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0

                if (source == NestedScrollSource.UserInput && atTop && available.y > 0f) {
                    accumulated += available.y
                    if (!triggered && accumulated >= thresholdPx) {
                        triggered = true
                        latestOnTriggered()
                    }
                    return Offset(0f, available.y)
                }

                if (available.y < 0f || !atTop) {
                    accumulated = 0f
                    triggered = false
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                accumulated = 0f
                triggered = false
                return Velocity.Zero
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerContent(
    apps: List<LauncherAppInfo>, prefs: LauncherPrefs, repository: AppRepository, query: String,
    onQuery: (String) -> Unit, onLaunch: (LauncherAppInfo) -> Unit,
    onLongPress: (LauncherAppInfo) -> Unit, labelOverrides: Map<String, String>,
    grid: Boolean, monochromeIcons: Boolean, initialSection: String, onClose: () -> Unit
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    var contactMatches by remember { mutableStateOf<List<ContactMatch>>(emptyList()) }
    var commandOutput by remember { mutableStateOf<String?>(null) }
    val commandMode = query.startsWith("/") || query.startsWith(">") || query.startsWith("$ ") || query.startsWith("! ")
    val contactPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && query.isNotBlank()) contactMatches = runCatching { DeepIntegrationEngine.searchContacts(context, query) }.getOrDefault(emptyList())
    }
    LaunchedEffect(query) {
        commandOutput = null
        if (query.isNotBlank() && !commandMode && ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            contactMatches = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { DeepIntegrationEngine.searchContacts(context, query) }.getOrDefault(emptyList()) }
        } else contactMatches = emptyList()
    }
    LaunchedEffect(Unit) { delay(180); focusRequester.requestFocus(); keyboard?.show() }
    LaunchedEffect(initialSection, apps) {
        if (initialSection.isNotBlank()) {
            val index = apps.indexOfFirst { it.label.firstOrNull()?.uppercaseChar()?.toString() == initialSection }
            if (index >= 0) listState.scrollToItem(index)
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xF20D1016)).imePadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Apps", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Text("Close", color = Color.White, modifier = Modifier.clickable { keyboard?.hide(); onClose() }.padding(10.dp))
        }
        Spacer(Modifier.height(10.dp))
        BasicTextField(
            value = query, onValueChange = onQuery, singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 16.sp),
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester).clip(RoundedCornerShape(15.dp))
                .background(Color.White.copy(alpha = .13f)).border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .45f), RoundedCornerShape(15.dp)).padding(horizontal = 15.dp, vertical = 14.dp),
            decorationBox = { inner -> Box { if (query.isEmpty()) Text("Search apps", color = Color.White.copy(alpha = .55f)); inner() } }
        )
        Spacer(Modifier.height(8.dp))
        if (commandMode) {
            Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color(0xFF151C26)) {
                Column(Modifier.padding(14.dp)) {
                    Text("ORP COMMAND", color = MaterialTheme.colorScheme.primary, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    Text(query, color = Color.White, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { commandOutput = DeepIntegrationEngine.dispatch(context, DeepIntegrationEngine.execute(context, query)) }) { Text("Run command") }
                    commandOutput?.let { Text(it, color = Color.White.copy(alpha = .8f), fontSize = 12.sp) }
                }
            }
        } else if (query.isNotBlank() && ContextCompat.checkSelfPermission(context, android.Manifest.permission.READ_CONTACTS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            TextButton(onClick = { contactPermission.launch(android.Manifest.permission.READ_CONTACTS) }) { Text("Allow contact search on this device", color = MaterialTheme.colorScheme.primary) }
        }
        if (!commandMode && contactMatches.isNotEmpty()) {
            Text("CONTACTS", color = Color.White.copy(alpha = .55f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            contactMatches.forEach { contact ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(contact.name, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(contact.phone, color = Color.White.copy(alpha = .55f), fontSize = 11.sp)
                    }
                    Text("Call", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { runCatching { context.startActivity(DeepIntegrationEngine.callIntent(contact.phone)) } }.padding(7.dp))
                    Text("SMS", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { runCatching { context.startActivity(DeepIntegrationEngine.smsIntent(contact.phone)) } }.padding(7.dp))
                    Text("WA", color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { runCatching { context.startActivity(DeepIntegrationEngine.whatsappIntent(contact.phone)) } }.padding(7.dp))
                }
            }
        }
        if (commandMode) Spacer(Modifier.weight(1f))
        else if (apps.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No apps found", color = Color.White) }
        else if (grid) {
            LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 20.dp)) {
                gridItems(apps, key = { it.componentName.flattenToString() }) { app ->
                    LauncherAppTile(app, labelOverrides[app.componentName.flattenToString()] ?: app.label, repository, compact = false, monochrome = monochromeIcons, onClick = { onLaunch(app) }, onLongClick = { onLongPress(app) })
                }
            }
        } else {
            val drawerTopPull = rememberTopPullConnection(listState, onClose)
            LazyColumn(
                modifier = Modifier.fillMaxSize().nestedScroll(drawerTopPull),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(when (prefs.rowSpacing()) { "compact" -> 0.dp; "relaxed" -> 9.dp; else -> 3.dp })
            ) {
                items(apps, key = { it.packageName }, contentType = { "app_row" }) { app ->
                    val appClick = remember(app, onLaunch) { { onLaunch(app) } }
                    val appLongClick = remember(app, onLongPress) { { onLongPress(app) } }
                    DrawerAppRow(
                        app,
                        labelOverrides[app.componentName.flattenToString()] ?: app.label,
                        repository,
                        monochromeIcons,
                        prefs = prefs,
                        onClick = appClick,
                        onLongClick = appLongClick
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(app: LauncherAppInfo, title: String, repository: AppRepository, monochrome: Boolean, prefs: LauncherPrefs, onClick: () -> Unit, onLongClick: () -> Unit) {
    val labelFont = when (prefs.fontStyle()) { "mono" -> FontFamily.Monospace; "serif" -> FontFamily.Serif; "rounded" -> FontFamily.SansSerif; else -> FontFamily.Default }
    val textColor = if (prefs.textTone() == "cream") Color(0xFFFFF1DC) else Color.White
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick)
        .padding(vertical = when (prefs.rowSpacing()) { "compact" -> 4.dp; "relaxed" -> 12.dp; else -> 8.dp }, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (prefs.showAppIcons()) {
            AppIconImage(app, repository, 42, monochrome)
            Spacer(Modifier.width(13.dp))
        }
        Text(title, color = textColor, fontSize = prefs.appLabelSize().sp, fontFamily = labelFont, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = androidx.compose.ui.text.TextStyle(shadow = when (prefs.textShadow()) {
                "off" -> Shadow(Color.Transparent, Offset.Zero, 0f)
                "strong" -> Shadow(Color.Black.copy(alpha = .9f), Offset(0f, 1.5f), 6f)
                else -> Shadow(Color.Black.copy(alpha = .55f), Offset(0f, 1.5f), 3f)
            }))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LauncherAppTile(app: LauncherAppInfo, title: String, repository: AppRepository, compact: Boolean, monochrome: Boolean = false, onClick: () -> Unit, onLongClick: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { LauncherPrefs(context) }
    val labelFont = when (prefs.fontStyle()) { "mono" -> FontFamily.Monospace; "serif" -> FontFamily.Serif; "rounded" -> FontFamily(Typeface.create("sans-serif-rounded", Typeface.NORMAL)); else -> FontFamily.Default }
    Column(Modifier.width(if (compact) 66.dp else 78.dp).combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(vertical = 7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (prefs.showAppIcons()) {
            AppIconImage(app, repository, if (compact) 52 else 46, monochrome)
            Spacer(Modifier.height(5.dp))
        }
        Text(title, color = if (prefs.textTone() == "cream") Color(0xFFFFF1DC) else Color.White,
            fontSize = prefs.appLabelSize().sp, fontFamily = labelFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppIconImage(app: LauncherAppInfo, repository: AppRepository, size: Int, monochrome: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember(context) { LauncherPrefs(context) }
    if (!prefs.showAppIcons()) return
    val mask = prefs.iconMask()
    val iconShape = when (mask) {
        "circle" -> CircleShape
        "squircle" -> RoundedCornerShape(28.dp)
        else -> RectangleShape
    }
    var icon by remember(app.packageName, app.activityName) {
        mutableStateOf(IconPackManager.peek(app))
    }
    LaunchedEffect(app.packageName, app.activityName) {
        if (icon == null) icon = IconPackManager.load(context.applicationContext, app)
    }
    val iconDp = prefs.iconSize().dp
    if (mask == "dots") {
        val dotPalette = listOf(Color(0xFF72E6B5), Color(0xFF55C9F2), Color(0xFFFFC36B), Color(0xFFC5A5FF), Color(0xFFFF8298))
        val dotColor = dotPalette[Math.floorMod(app.packageName.hashCode(), dotPalette.size)]
        Box(Modifier.size(iconDp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(iconDp * .42f).clip(CircleShape).background(dotColor))
        }
    } else {
        Box(
            Modifier.size(iconDp).clip(iconShape)
                .background(Color.White.copy(alpha = .13f)),
            contentAlignment = Alignment.Center
        ) {
            val resolved = icon
            if (resolved != null) {
                Image(
                    bitmap = resolved,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize().padding(4.dp),
                    contentScale = ContentScale.Fit,
                    colorFilter = if (monochrome || mask == "monochrome") ColorFilter.tint(Color.White) else null
                )
            } else {
                Text(app.label.take(1).uppercase(), color = Color.White, fontSize = 19.sp)
            }
        }
    }
}

@Composable
private fun AppActionsDialog(
    app: LauncherAppInfo, pinned: Boolean, canUninstall: Boolean, onDismiss: () -> Unit,
    onPin: () -> Unit, onRename: () -> Unit, onHide: () -> Unit,
    onInfo: () -> Unit, onUninstall: () -> Unit, onEditFolder: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label) },
        text = {
            Column {
                TextButton(onClick = onPin, modifier = Modifier.fillMaxWidth()) { Text(if (pinned) "Unpin from home" else "Pin to home") }
                TextButton(onClick = onRename, modifier = Modifier.fillMaxWidth()) { Text("Rename app") }
                TextButton(onClick = onEditFolder, modifier = Modifier.fillMaxWidth()) { Text("Edit Pop-Up Folder") }
                TextButton(onClick = onHide, modifier = Modifier.fillMaxWidth()) { Text("Hide app") }
                TextButton(onClick = onInfo, modifier = Modifier.fillMaxWidth()) { Text("App info") }
                if (canUninstall) TextButton(onClick = onUninstall, modifier = Modifier.fillMaxWidth()) { Text("Uninstall") }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}


