package com.ahsanibnewalid.launcherapp

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class LockScreenAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onServiceConnected() {
        super.onServiceConnected()
        active = this
    }

    override fun onDestroy() {
        if (active === this) active = null
        super.onDestroy()
    }

    companion object {
        @Volatile private var active: LockScreenAccessibilityService? = null
        fun lock(): Boolean = active?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) == true
        fun notifications(): Boolean = active?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) == true
        fun isEnabled(): Boolean = active != null
    }
}
