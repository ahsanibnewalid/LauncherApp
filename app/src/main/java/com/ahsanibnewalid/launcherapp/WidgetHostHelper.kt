package com.ahsanibnewalid.launcherapp

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

/** Owns the launcher AppWidgetHost and persists allocated widget ids. */
class WidgetHostHelper(context: Context) {
    companion object {
        const val HOST_ID = 0x4A11
        const val REQUEST_PICK_WIDGET = 0x4A12
        private const val PREFS = "launcher_widget_host"
        private const val KEY_WIDGET_IDS = "widget_ids"
    }

    private val appContext = context.applicationContext
    val manager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    private val host = AppWidgetHost(appContext, HOST_ID)
    private val preferences = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun startListening() { runCatching { host.startListening() } }
    fun stopListening() { runCatching { host.stopListening() } }

    fun allocateWidgetId(): Int = host.allocateAppWidgetId().also { id ->
        rememberWidget(id)
    }

    fun pickerIntent(widgetId: Int): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_PICK)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)

    fun widgetIds(): List<Int> =
        preferences.getStringSet(KEY_WIDGET_IDS, emptySet()).orEmpty()
            .mapNotNull { it.toIntOrNull() }
            .filter { manager.getAppWidgetInfo(it) != null }

    fun rememberWidget(widgetId: Int) {
        val ids = preferences.getStringSet(KEY_WIDGET_IDS, emptySet()).orEmpty().toMutableSet()
        ids.add(widgetId.toString())
        preferences.edit().putStringSet(KEY_WIDGET_IDS, ids).apply()
    }

    fun acceptPickerResult(resultCode: Int, data: Intent?): Int? {
        if (resultCode != Activity.RESULT_OK || data == null) return null
        val id = data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        if (id < 0 || manager.getAppWidgetInfo(id) == null) return null
        rememberWidget(id)
        return id
    }

    fun bindWidget(widgetId: Int, provider: ComponentName): Boolean {
        val allowed = manager.bindAppWidgetIdIfAllowed(widgetId, provider)
        if (allowed) rememberWidget(widgetId)
        return allowed
    }

    fun bindPermissionIntent(widgetId: Int, provider: ComponentName): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)

    fun configurationIntent(widgetId: Int): Intent? {
        val configure = manager.getAppWidgetInfo(widgetId)?.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .setComponent(configure)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
    }

    fun createHostView(widgetId: Int): AppWidgetHostView? {
        val info = manager.getAppWidgetInfo(widgetId) ?: return null
        return runCatching {
            host.createView(appContext, widgetId, info).apply {
                setAppWidget(widgetId, info)
                id = View.generateViewId()
            }
        }.getOrNull()
    }

    fun removeWidget(widgetId: Int) {
        runCatching { host.deleteAppWidgetId(widgetId) }
        val ids = preferences.getStringSet(KEY_WIDGET_IDS, emptySet()).orEmpty().toMutableSet()
        ids.remove(widgetId.toString())
        preferences.edit().putStringSet(KEY_WIDGET_IDS, ids).apply()
    }
}

@Composable
fun HostedAndroidWidget(
    helper: WidgetHostHelper,
    widgetId: Int,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            helper.createHostView(widgetId) ?: FrameLayout(context).apply {
                minimumHeight = (96 * resources.displayMetrics.density).toInt()
            }
        }
    )
}
