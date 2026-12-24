package com.ahsanibnewalid.launcherapp

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.ahsanibnewalid.launcherapp.data.LauncherAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Asynchronous launcher-icon loader.
 *
 * PackageManager access, drawable rasterization and ImageBitmap conversion all
 * run on Dispatchers.IO. UI code should call peek() during composition and load()
 * from a LaunchedEffect; never resolve an icon from inside a LazyColumn item.
 */
object IconPackManager {
    private const val ICON_SIZE_PX = 96
    private const val CACHE_SIZE_BYTES = 8 * 1024 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(CACHE_SIZE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }

    private fun cacheKey(app: LauncherAppInfo): String =
        "${app.packageName}/${app.activityName}"

    /** Non-blocking cache-only lookup. This method never accesses PackageManager. */
    fun peek(app: LauncherAppInfo): ImageBitmap? = cache.get(cacheKey(app))

    /**
     * Resolve and rasterize an app icon off the main thread.
     * Concurrent misses may perform duplicate work, but cache access remains safe.
     */
    suspend fun load(context: Context, app: LauncherAppInfo): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val key = cacheKey(app)
            cache.get(key)?.let { return@withContext it }

            val packageManager = context.applicationContext.packageManager
            val drawable = runCatching {
                packageManager.getActivityIcon(
                    ComponentName(app.packageName, app.activityName)
                )
            }.recoverCatching {
                packageManager.getApplicationIcon(app.packageName)
            }.getOrNull() ?: return@withContext null

            val bitmap = runCatching { rasterize(drawable) }.getOrNull()
                ?: return@withContext null
            val imageBitmap = bitmap.asImageBitmap()
            cache.put(key, imageBitmap)
            imageBitmap
        }

    /** Clear all cached icons, or only entries belonging to one package. */
    fun invalidate(packageName: String? = null) {
        if (packageName == null) {
            cache.evictAll()
            return
        }

        cache.snapshot().keys
            .filter { it.startsWith("$packageName/") }
            .forEach(cache::remove)
    }

    /** Draws the source drawable into a fixed 96x96 ARGB bitmap. */
    private fun rasterize(source: Drawable): Bitmap {
        val output = Bitmap.createBitmap(
            ICON_SIZE_PX,
            ICON_SIZE_PX,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(output)
        val drawable = source.mutate()
        val previousBounds = drawable.bounds

        try {
            drawable.setBounds(0, 0, ICON_SIZE_PX, ICON_SIZE_PX)
            drawable.draw(canvas)
        } finally {
            drawable.bounds = previousBounds
        }

        return output
    }
}
