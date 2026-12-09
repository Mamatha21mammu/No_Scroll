package com.mamatha.noscrollai

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class AppDetectionService : AccessibilityService() {

    companion object {
        private const val TAG = "AppDetectionService"
        var currentApp: String = ""
            private set
        var isServiceRunning = false
            private set

        private var callback: ((String) -> Unit)? = null

        fun setAppChangeCallback(callback: (String) -> Unit) {
            this.callback = callback
        }

        fun removeAppChangeCallback() {
            this.callback = null
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
        Log.d(TAG, "Accessibility Service connected and running")

        // Configure service
        val info = AccessibilityServiceInfo().apply {
            eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
        }
        serviceInfo = info
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return

            // Filter out system UI and our own app
            if (packageName.contains("systemui") ||
                packageName.contains("launcher") ||
                packageName == "com.mamatha.noscrollai") {
                return
            }

            if (packageName != currentApp) {
                currentApp = packageName
                Log.d(TAG, "App changed to: $packageName")
                callback?.invoke(packageName)
            }
        }
    }

    override fun onInterrupt() {
        Log.d(TAG, "Accessibility Service interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        isServiceRunning = false
        currentApp = ""
        callback = null
        Log.d(TAG, "Accessibility Service destroyed")
    }
}