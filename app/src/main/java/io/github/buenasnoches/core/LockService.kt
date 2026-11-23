package io.github.buenasnoches.core

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Accessibility service whose only job is GLOBAL_ACTION_LOCK_SCREEN (Android 9+).
 * Unlike DevicePolicyManager.lockNow(), this is the same as pressing the power
 * button: fingerprint, face and swipe unlock keep working and no PIN is forced.
 */
class LockService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var instance: LockService? = null

        fun lock(): Boolean {
            val service = instance ?: return false
            Handler(Looper.getMainLooper()).post {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            }
            return true
        }

        fun isEnabled(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            val me = ComponentName(context, LockService::class.java)
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }
    }
}
