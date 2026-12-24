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
 * Small, process-local launcher icon cache.
 *
 * PackageManager icon lookup, drawable rasterization and scaling all happen on
 * Dispatchers.IO. Compose callers should only use peek() during composition.
 */
object IconPackManager {
    private const val ICON_SIZE_PX = 96
    private const val CACHE_SIZE_BYTES = 8 * 1024 * 1024

    private val cache = object : LruCache<String, ImageBitmap>(CACHE_SIZE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }

    private fun cacheKey(app: LauncherAppInfo): String =
        app.packageName + "/" + app.activityName

    /** Fast, non-blocking cache lookup. Never loads an icon from PackageManager. */
    fun peek(app: LauncherAppInfo): ImageBitmap? = cache.get(cacheKey(app))

    /** Loads, rasterizes and resizes an app icon off the main thread. */
    suspend fun load(context: Context, app: LauncherAppInfo): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val key = cacheKey(app)
            cache.get(key)?.let { return@withContext it }

            val packageManager = context.applicationContext.packageManager
            val drawable = runCatching {
                packageManager.getActivityIcon(ComponentName(app.packageName, app.activityName))
            }.recoverCatching {
                packageManager.getApplicationIcon(app.packageName)
            }.getOrNull() ?: return@withContext null

            val bitmap = runCatching { rasterize(drawable) }.getOrNull()
                ?: return@withContext null
            val image = bitmap.asImageBitmap()
            cache.put(key, image)
            image
        }

    /** Removes stale icons after package changes or an icon-pack refresh. */
    fun invalidate(packageName: String? = null) {
        if (packageName == null) {
            cache.evictAll()
            return
        }
        val snapshot = synchronized(cache) {
            (0 until cache.snapshot().size).map { cache.snapshot().keys.elementAt(it) }
        }
        snapshot.filter { it.startsWith("$packageName/") }.forEach(cache::remove)
    }

    private fun rasterize(source: Drawable): Bitmap {
        val output = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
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
