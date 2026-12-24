package com.ahsanibnewalid.launcherapp

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import com.ahsanibnewalid.launcherapp.data.AppRepository
import com.ahsanibnewalid.launcherapp.data.LauncherAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private lateinit var repository: AppRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window.navigationBarColor = android.graphics.Color.TRANSPARENT

        repository = AppRepository(applicationContext).also { it.start() }

        setContent {
            MaterialTheme {
                LauncherScreen(repository)
            }
        }
    }

    override fun onDestroy() {
        if (::repository.isInitialized) repository.close()
        super.onDestroy()
    }
}

@Composable
private fun LauncherScreen(repository: AppRepository) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = LocalHapticFeedback.current
    val apps by repository.apps.collectAsState()

    val prefs = remember {
        context.getSharedPreferences("launcher_preferences", Context.MODE_PRIVATE)
    }
    val favoriteKeys = remember {
        mutableStateListOf<String>().apply {
            addAll(
                prefs.getStringSet("favorite_apps", emptySet())
                    ?.toList().orEmpty().take(5)
            )
        }
    }

    var drawerOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    fun closeDrawer() {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
        searchQuery = ""
        drawerOpen = false
    }

    BackHandler(enabled = true) {
        if (drawerOpen) closeDrawer()
        // Home-screen Back is intentionally consumed.
    }

    val appMap = remember(apps) {
        apps.associateBy { it.componentName.flattenToString() }
    }

    LaunchedEffect(apps) {
        if (apps.isNotEmpty()) {
            val installed = apps.mapTo(mutableSetOf()) {
                it.componentName.flattenToString()
            }
            val stale = favoriteKeys.filterNot { it in installed }
            if (stale.isNotEmpty()) {
                favoriteKeys.removeAll(stale.toSet())
                prefs.edit().putStringSet("favorite_apps", favoriteKeys.toSet()).apply()
            }
        }
    }

    val favorites = favoriteKeys.mapNotNull { appMap[it] }.take(5)

    fun toggleFavorite(app: LauncherAppInfo) {
        val key = app.componentName.flattenToString()
        if (key in favoriteKeys) {
            favoriteKeys.remove(key)
        } else if (favoriteKeys.size < 5) {
            favoriteKeys.add(key)
        } else {
            Toast.makeText(context, "You can pin up to 5 apps", Toast.LENGTH_SHORT).show()
        }
        prefs.edit().putStringSet("favorite_apps", favoriteKeys.toSet()).apply()
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun launch(app: LauncherAppInfo) {
        closeDrawer()
        try {
            context.startActivity(repository.getLaunchIntent(app))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "This app is no longer available", Toast.LENGTH_SHORT).show()
            repository.refreshNow()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Unable to open this app", Toast.LENGTH_SHORT).show()
            repository.refreshNow()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (!drawerOpen) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        var totalDrag = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount -> totalDrag += dragAmount },
                            onDragEnd = {
                                if (totalDrag < -55f) drawerOpen = true
                                totalDrag = 0f
                            },
                            onDragCancel = { totalDrag = 0f }
                        )
                    }
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(48.dp))
                ClockWidget()
                Spacer(Modifier.weight(1f))
                if (favorites.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(favorites, key = { it.componentName.flattenToString() }) { app ->
                            AppIcon(
                                app = app,
                                repository = repository,
                                onClick = { launch(app) },
                                onLongClick = { toggleFavorite(app) },
                                compact = true
                            )
                        }
                    }
                } else {
                    Text(
                        "Long-press an app in the drawer to pin it",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    "Swipe up to open apps",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(22.dp))
            }
        }

        AnimatedVisibility(
            visible = drawerOpen,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 8 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 8 })
        ) {
            AppDrawer(
                apps = apps,
                repository = repository,
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                onAppClick = ::launch,
                onAppLongClick = ::toggleFavorite,
                onClose = ::closeDrawer
            )
        }
    }
}

@Composable
private fun ClockWidget() {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(30_000)
        }
    }
    val time = remember(now) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now))
    }
    val date = remember(now) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(now))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            time,
            color = Color.White,
            fontSize = 64.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-2).sp
        )
        Text(date, color = Color.White.copy(alpha = 0.88f), fontSize = 15.sp)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIcon(
    app: LauncherAppInfo,
    repository: AppRepository,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    compact: Boolean
) {
    val icon by produceState<ImageBitmap?>(initialValue = null, app.componentName) {
        val drawable = repository.loadIcon(app)
        value = drawable?.let { drawableToBitmap(it) }
    }

    Column(
        modifier = Modifier
            .width(if (compact) 68.dp else 76.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 54.dp else 48.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Color.White.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon!!,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize().padding(5.dp),
                    contentScale = ContentScale.Fit
                )
            } else {
                Text(
                    app.label.take(1).uppercase(),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            app.label,
            color = Color.White,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AppDrawer(
    apps: List<LauncherAppInfo>,
    repository: AppRepository,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAppClick: (LauncherAppInfo) -> Unit,
    onAppLongClick: (LauncherAppInfo) -> Unit,
    onClose: () -> Unit
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val filtered = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF20D1016))
            .imePadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Apps",
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.weight(1f))
            Text(
                "Close",
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onClose() }
                    .padding(10.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        BasicTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            textStyle = androidx.compose.ui.text.TextStyle(
                color = Color.White,
                fontSize = 16.sp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            decorationBox = { inner ->
                Box {
                    if (searchQuery.isEmpty()) {
                        Text("Search apps", color = Color.White.copy(alpha = 0.55f))
                    }
                    inner()
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No apps found", color = Color.White.copy(alpha = 0.75f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.componentName.flattenToString() }) { app ->
                    DrawerAppRow(
                        app = app,
                        repository = repository,
                        onClick = { onAppClick(app) },
                        onLongClick = { onAppLongClick(app) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: LauncherAppInfo,
    repository: AppRepository,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val icon by produceState<ImageBitmap?>(initialValue = null, app.componentName) {
        value = repository.loadIcon(app)?.let { drawableToBitmap(it) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Image(
                    bitmap = icon!!,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(4.dp)
                )
            } else {
                Text(app.label.take(1).uppercase(), color = Color.White)
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(
            app.label,
            color = Color.White,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private suspend fun drawableToBitmap(drawable: Drawable): ImageBitmap? =
    withContext(Dispatchers.Main) {
        runCatching {
            val width = drawable.intrinsicWidth.coerceIn(1, 192)
            val height = drawable.intrinsicHeight.coerceIn(1, 192)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(bitmap)
            val oldBounds = drawable.bounds
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            drawable.bounds = oldBounds
            bitmap.asImageBitmap()
        }.getOrNull()
    }
