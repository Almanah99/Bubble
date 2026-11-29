package com.example.bubble

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat

class NotificationListener : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) return

        val packageName = event.packageName?.toString().orEmpty()
        if (packageName == this.packageName) return

        val text = event.text.joinToString(" ").trim()
        val intent = Intent(this, BubbleService::class.java).apply {
            putExtra(BubbleService.EXTRA_MESSAGE, text)
            putExtra(BubbleService.EXTRA_PACKAGE, packageName)
        }
        ContextCompat.startForegroundService(this, intent)
    }

    override fun onInterrupt() = Unit
}
