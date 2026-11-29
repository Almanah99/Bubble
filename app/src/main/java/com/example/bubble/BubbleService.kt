package com.example.bubble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import kotlin.math.abs

class BubbleService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private var bubbleView: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var lastMessage: String = ""
    private var sourcePackage: String = ""

    private val colorListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == PREF_COLOR) updateBubbleColor()
        }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.registerOnSharedPreferenceChangeListener(colorListener)
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        lastMessage = intent?.getStringExtra(EXTRA_MESSAGE).orEmpty()
        sourcePackage = intent?.getStringExtra(EXTRA_PACKAGE).orEmpty()
        showBubble()
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Bubble",
                NotificationManager.IMPORTANCE_MIN
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Bubble")
            .setContentText("Пузырёк активен")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun showBubble() {
        val view = bubbleView
        if (view == null) {
            val created = TextView(this).apply {
                text = "B"
                setTextColor(Color.WHITE)
                textSize = 18f
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener { openSourceApp() }
                background = circleDrawable(currentColor())
                setOnTouchListener(DragListener())
            }
            val params = WindowManager.LayoutParams(
                dp(56),
                dp(56),
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(16)
                y = dp(120)
            }
            windowManager.addView(created, params)
            bubbleView = created
            bubbleParams = params
        } else {
            updateBubbleColor()
        }

        if (lastMessage.isNotBlank()) {
            view?.contentDescription = lastMessage
        }
    }

    private fun openSourceApp() {
        val target = sourcePackage.ifBlank { packageName }
        val launch = packageManager.getLaunchIntentForPackage(target)
            ?: packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(launch)
        }
        if (lastMessage.isNotBlank()) {
            Toast.makeText(this, lastMessage, Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateBubbleColor() {
        bubbleView?.background = circleDrawable(currentColor())
    }

    private fun currentColor(): Int =
        prefs.getInt(PREF_COLOR, Color.parseColor("#25D366"))

    private fun circleDrawable(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    @Suppress("DEPRECATION")
    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private inner class DragListener : View.OnTouchListener {
        private val touchSlop = ViewConfiguration.get(this@BubbleService).scaledTouchSlop
        private var startX = 0
        private var startY = 0
        private var downRawX = 0f
        private var downRawY = 0f
        private var dragging = false

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            val params = bubbleParams ?: return false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                        dragging = true
                    }
                    if (dragging) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        windowManager.updateViewLayout(view, params)
                    }
                    return true
                }

                MotionEvent.ACTION_UP -> {
                    if (!dragging) view.performClick()
                    return true
                }
            }
            return false
        }
    }

    override fun onDestroy() {
        prefs.unregisterOnSharedPreferenceChangeListener(colorListener)
        bubbleView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        bubbleView = null
        bubbleParams = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_PACKAGE = "extra_package"
        private const val CHANNEL_ID = "bubble_service"
        private const val NOTIFICATION_ID = 1
        private const val PREFS_NAME = "BubblePrefs"
        private const val PREF_COLOR = "bubble_color"
    }
}
