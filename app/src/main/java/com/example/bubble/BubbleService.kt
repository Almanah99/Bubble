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
import kotlin.math.roundToInt

class BubbleService : Service() {
    private lateinit var windowManager: WindowManager
    private lateinit var prefs: SharedPreferences
    private var bubbleView: TextView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var lastMessage: String = ""
    private var sourcePackage: String = ""

    private val appearanceListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key in BubblePrefs.BUBBLE_KEYS) updateBubble()
        }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        prefs = BubblePrefs.get(this)
        prefs.registerOnSharedPreferenceChangeListener(appearanceListener)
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
        if (bubbleView == null) {
            val created = TextView(this).apply {
                text = "B"
                gravity = Gravity.CENTER
                isClickable = true
                setOnClickListener { openSourceApp() }
                setOnTouchListener(DragListener())
            }
            val params = WindowManager.LayoutParams(
                dp(size()),
                dp(size()),
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(16)
                y = dp(120)
            }
            bubbleView = created
            bubbleParams = params
            windowManager.addView(created, params)
        }
        applyAppearance()
        if (lastMessage.isNotBlank()) {
            bubbleView?.contentDescription = lastMessage
        }
    }

    private fun updateBubble() {
        if (bubbleView != null) applyAppearance()
    }

    private fun applyAppearance() {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return

        val color = currentColor()
        val sizePx = dp(size())
        params.width = sizePx
        params.height = sizePx
        applyBlur(params)

        view.textSize = (size() * 0.32f).coerceAtLeast(14f)
        view.setTextColor(if (Color.luminance(color) > 0.5f) Color.BLACK else Color.WHITE)
        view.background = bubbleDrawable(color)
        windowManager.updateViewLayout(view, params)
    }

    private fun currentColor(): Int {
        val red = prefs.getInt(BubblePrefs.BUBBLE_RED, BubblePrefs.DEFAULT_RED)
        val green = prefs.getInt(BubblePrefs.BUBBLE_GREEN, BubblePrefs.DEFAULT_GREEN)
        val blue = prefs.getInt(BubblePrefs.BUBBLE_BLUE, BubblePrefs.DEFAULT_BLUE)
        val alphaPercent = prefs.getInt(BubblePrefs.BUBBLE_ALPHA, BubblePrefs.DEFAULT_ALPHA)
        val alpha = (alphaPercent * 255 / 100).coerceIn(0, 255)
        val contrast = prefs.getInt(BubblePrefs.BUBBLE_CONTRAST, BubblePrefs.DEFAULT_CONTRAST) / 100f
        val saturation =
            prefs.getInt(BubblePrefs.BUBBLE_SATURATION, BubblePrefs.DEFAULT_SATURATION) / 100f
        val brightness =
            prefs.getInt(BubblePrefs.BUBBLE_BRIGHTNESS, BubblePrefs.DEFAULT_BRIGHTNESS) / 100f

        val hsv = FloatArray(3)
        Color.colorToHSV(Color.rgb(red, green, blue), hsv)
        hsv[1] = (hsv[1] * saturation).coerceIn(0f, 1f)
        hsv[2] = (hsv[2] * brightness).coerceIn(0f, 1f)
        val base = Color.HSVToColor(hsv)

        return Color.argb(
            alpha,
            adjustContrast(Color.red(base), contrast),
            adjustContrast(Color.green(base), contrast),
            adjustContrast(Color.blue(base), contrast)
        )
    }

    private fun adjustContrast(channel: Int, contrast: Float): Int =
        (((channel - 128f) * contrast) + 128f).roundToInt().coerceIn(0, 255)

    private fun bubbleDrawable(color: Int): GradientDrawable {
        val sharpness =
            prefs.getInt(BubblePrefs.BUBBLE_SHARPNESS, BubblePrefs.DEFAULT_SHARPNESS)
        val borderAlpha = (sharpness * 255 / 100).coerceIn(0, 255)
        val borderColor = if (Color.luminance(color) > 0.5f) {
            Color.argb(borderAlpha, 0, 0, 0)
        } else {
            Color.argb(borderAlpha, 255, 255, 255)
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            if (borderAlpha > 0) setStroke(dp(2).coerceAtLeast(1), borderColor)
        }
    }

    private fun applyBlur(params: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blur = prefs.getInt(BubblePrefs.BUBBLE_BLUR, BubblePrefs.DEFAULT_BLUR)
            runCatching { params.setBlurBehindRadius(dp(blur)) }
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

    private fun size(): Int =
        prefs.getInt(BubblePrefs.BUBBLE_SIZE, BubblePrefs.DEFAULT_SIZE)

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
        prefs.unregisterOnSharedPreferenceChangeListener(appearanceListener)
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
    }
}
