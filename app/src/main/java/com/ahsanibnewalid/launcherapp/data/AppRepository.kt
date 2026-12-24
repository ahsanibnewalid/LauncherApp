package com.ahsanibnewalid.launcherapp.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.content.pm.ResolveInfo
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

data class LauncherAppInfo(
    val label: String,
    val packageName: String,
    val activityName: String
) {
    val componentName: ComponentName
        get() = ComponentName(packageName, activityName)
}

class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val packageManager = appContext.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val mutableApps = MutableStateFlow<List<LauncherAppInfo>>(emptyList())
    val apps: StateFlow<List<LauncherAppInfo>> = mutableApps.asStateFlow()

    private var refreshJob: Job? = null
    private var started = false

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            scheduleRefresh()
        }
    }

    fun start() {
        if (started) return
        started = true

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
            addDataScheme("package")
        }

        if (Build.VERSION.SDK_INT >= 33) {
            appContext.registerReceiver(packageReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            appContext.registerReceiver(packageReceiver, filter)
        }
        scheduleRefresh()
    }

    fun refreshNow() {
        scope.launch {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val results = if (Build.VERSION.SDK_INT >= 33) {
                packageManager.queryIntentActivities(
                    intent,
                    PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            }

            val collator = Collator.getInstance(Locale.getDefault())
            val mapped = results.mapNotNull { info: ResolveInfo ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (!activity.enabled || !activity.applicationInfo.enabled) return@mapNotNull null
                val label = runCatching { info.loadLabel(packageManager).toString() }
                    .getOrDefault(activity.packageName)
                LauncherAppInfo(label, activity.packageName, activity.name)
            }.distinctBy { it.componentName.flattenToString() }
                .sortedWith { a, b ->
                    val byLabel = collator.compare(a.label, b.label)
                    if (byLabel != 0) byLabel else a.packageName.compareTo(b.packageName)
                }

            mutableApps.value = mapped
        }
    }

    suspend fun loadIcon(app: LauncherAppInfo): Drawable? = withContext(Dispatchers.IO) {
        runCatching { packageManager.getActivityIcon(app.componentName) }
            .recoverCatching { packageManager.getApplicationIcon(app.packageName) }
            .getOrNull()
    }

    fun getLaunchIntent(app: LauncherAppInfo): Intent =
        Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = app.componentName
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun scheduleRefresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            delay(250)
            refreshNow()
        }
    }

    fun close() {
        if (!started) return
        started = false
        runCatching { appContext.unregisterReceiver(packageReceiver) }
        scope.cancel()
    }
}
