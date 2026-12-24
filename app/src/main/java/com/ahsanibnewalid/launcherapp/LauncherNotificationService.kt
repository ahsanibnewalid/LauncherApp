package com.ahsanibnewalid.launcherapp

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NotificationPreview(
    val packageName: String,
    val title: String,
    val text: String,
    internal val key: String
) {
    val displayText: String
        get() = listOf(title, text).filter { it.isNotBlank() }.distinct().joinToString(" · ")
}

class LauncherNotificationService : NotificationListenerService() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        rebuildCache()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val extras = sbn.notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT))?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        synchronized(lock) {
            val next = cache.value.toMutableMap()
            next[sbn.packageName] = NotificationPreview(sbn.packageName, title, text, sbn.key)
            cache.value = next
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        synchronized(lock) {
            val next = cache.value.toMutableMap()
            if (next[sbn.packageName]?.key == sbn.key) {
                val replacement = runCatching {
                    activeNotifications?.filter { it.packageName == sbn.packageName }?.maxByOrNull { it.postTime }
                }.getOrNull()
                if (replacement == null) next.remove(sbn.packageName)
                else {
                    val extras = replacement.notification.extras
                    val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                    val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                        ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
                    if (title.isBlank() && text.isBlank()) next.remove(sbn.packageName)
                    else next[sbn.packageName] = NotificationPreview(sbn.packageName, title, text, replacement.key)
                }
                cache.value = next
            }
        }
    }

    private fun rebuildCache() {
        val next = mutableMapOf<String, NotificationPreview>()
        activeNotifications?.forEach { sbn ->
            if (sbn.packageName == packageName) return@forEach
            val extras = sbn.notification.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
            if (title.isNotBlank() || text.isNotBlank()) {
                next[sbn.packageName] = NotificationPreview(sbn.packageName, title, text, sbn.key)
            }
        }
        synchronized(lock) { cache.value = next }
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        private val lock = Any()
        private val cache = MutableStateFlow<Map<String, NotificationPreview>>(emptyMap())
        val previews: StateFlow<Map<String, NotificationPreview>> = cache.asStateFlow()
        @Volatile private var instance: LauncherNotificationService? = null

        fun dismiss(packageName: String): Boolean {
            val service = instance ?: return false
            val preview = cache.value[packageName] ?: return false
            return runCatching { service.cancelNotification(preview.key); true }.getOrDefault(false)
        }
    }
}
