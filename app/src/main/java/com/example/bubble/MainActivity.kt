package com.example.bubble

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private lateinit var title: TextView
    private lateinit var settingsButton: TextView
    private lateinit var monochromeButton: TextView
    private var overlayRequested = false
    private var accessibilityRequested = false
    private val defaultBackground = Color.parseColor("#121212")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = BubblePrefs.get(this)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(40), dp(40), dp(40), dp(40))
        }

        title = TextView(this).apply {
            text = "Настройка Bubble"
            textSize = 20f
            gravity = Gravity.CENTER
        }

        monochromeButton = TextView(this).apply {
            text = "Ч/Б"
            textSize = 16f
            setPadding(dp(24), 0, 0, 0)
            contentDescription = "Переключить чёрный и белый пузырёк"
            setOnClickListener { toggleMonochromeBubble() }
        }

        settingsButton = TextView(this).apply {
            text = "⚙"
            textSize = 24f
            setPadding(dp(24), 0, 0, 0)
            contentDescription = "Настройки пузырька"
            setOnClickListener { showSettingsDialog() }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            title,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        header.addView(monochromeButton)
        header.addView(settingsButton)
        root.addView(header)

        root.addView(Button(this).apply {
            text = "1. Разрешить показ поверх окон"
            setOnClickListener { openOverlaySettings() }
        })

        root.addView(Button(this).apply {
            text = "2. Включить службу уведомлений"
            setOnClickListener { openAccessibilitySettings() }
        })

        setContentView(root)
        applyBackground()
        requestNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        requestMissingPermissions()
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_REQUEST_CODE
            )
        }
    }

    private fun requestMissingPermissions() {
        if (!Settings.canDrawOverlays(this)) {
            if (!overlayRequested) {
                overlayRequested = true
                openOverlaySettings()
            }
            return
        }
        if (!isAccessibilityServiceEnabled() && !accessibilityRequested) {
            accessibilityRequested = true
            openAccessibilitySettings()
        }
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        runCatching { startActivity(intent) }
    }

    private fun openAccessibilitySettings() {
        runCatching { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val fullComponent = "$packageName/${NotificationListener::class.java.name}"
        val shortComponent = "$packageName/.${NotificationListener::class.java.simpleName}"
        return enabled.split(':').any {
            it.equals(fullComponent, ignoreCase = true) ||
                it.equals(shortComponent, ignoreCase = true)
        }
    }

    private fun showSettingsDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(8))
        }

        container.addView(sectionLabel("Фон приложения"))
        container.addView(Button(this).apply {
            text = "Выбрать цвет фона"
            setOnClickListener { showBackgroundColorDialog() }
        })

        container.addView(sectionLabel("Цвет пузырька"))
        addSlider(container, "Красный", BubblePrefs.BUBBLE_RED, 0, 255, BubblePrefs.DEFAULT_RED)
        addSlider(container, "Зелёный", BubblePrefs.BUBBLE_GREEN, 0, 255, BubblePrefs.DEFAULT_GREEN)
        addSlider(container, "Синий", BubblePrefs.BUBBLE_BLUE, 0, 255, BubblePrefs.DEFAULT_BLUE)

        container.addView(sectionLabel("Эффекты пузырька"))
        addSlider(container, "Прозрачность, %", BubblePrefs.BUBBLE_ALPHA, 0, 100, BubblePrefs.DEFAULT_ALPHA)
        addSlider(container, "Контраст, %", BubblePrefs.BUBBLE_CONTRAST, 0, 200, BubblePrefs.DEFAULT_CONTRAST)
        addSlider(container, "Чёткость", BubblePrefs.BUBBLE_SHARPNESS, 0, 100, BubblePrefs.DEFAULT_SHARPNESS)
        addSlider(container, "Размытие", BubblePrefs.BUBBLE_BLUR, 0, 25, BubblePrefs.DEFAULT_BLUR)
        addSlider(container, "Насыщенность, %", BubblePrefs.BUBBLE_SATURATION, 0, 200, BubblePrefs.DEFAULT_SATURATION)
        addSlider(container, "Яркость, %", BubblePrefs.BUBBLE_BRIGHTNESS, 0, 200, BubblePrefs.DEFAULT_BRIGHTNESS)
        addSlider(container, "Размер, dp", BubblePrefs.BUBBLE_SIZE, 40, 120, BubblePrefs.DEFAULT_SIZE)

        val scroll = ScrollView(this).apply { addView(container) }
        AlertDialog.Builder(this)
            .setTitle("Настройки")
            .setView(scroll)
            .setPositiveButton("Готово", null)
            .show()
    }

    private fun addSlider(
        parent: LinearLayout,
        label: String,
        key: String,
        min: Int,
        max: Int,
        default: Int
    ) {
        val current = prefs.getInt(key, default)
        val valueView = TextView(this).apply {
            text = current.toString()
            setPadding(dp(8), 0, 0, 0)
        }
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(
                TextView(this@MainActivity).apply { text = label },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(valueView)
        }
        val seekBar = SeekBar(this).apply {
            this.max = max - min
            progress = current - min
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    val value = progress + min
                    valueView.text = value.toString()
                    prefs.edit().putInt(key, value).apply()
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar?) = Unit
            })
        }
        parent.addView(row)
        parent.addView(seekBar)
    }

    private fun sectionLabel(label: String) = TextView(this).apply {
        text = label
        textSize = 16f
        setPadding(0, dp(16), 0, dp(4))
    }

    private fun showBackgroundColorDialog() {
        val colors = linkedMapOf(
            "Чёрный (Material)" to defaultBackground,
            "Тёмно-серый" to Color.parseColor("#1E1E1E"),
            "Синий" to Color.parseColor("#0D47A1"),
            "Зелёный" to Color.parseColor("#1B5E20"),
            "Фиолетовый" to Color.parseColor("#4A148C"),
            "Белый" to Color.parseColor("#FFFFFF")
        )
        val names = colors.keys.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Цвет фона приложения")
            .setItems(names) { _, which ->
                prefs.edit()
                    .putInt(BubblePrefs.APP_BACKGROUND, colors.getValue(names[which]))
                    .apply()
                applyBackground()
            }
            .show()
    }

    private fun toggleMonochromeBubble() {
        val current = Color.rgb(
            prefs.getInt(BubblePrefs.BUBBLE_RED, BubblePrefs.DEFAULT_RED),
            prefs.getInt(BubblePrefs.BUBBLE_GREEN, BubblePrefs.DEFAULT_GREEN),
            prefs.getInt(BubblePrefs.BUBBLE_BLUE, BubblePrefs.DEFAULT_BLUE)
        )
        val next = if (Color.luminance(current) < 0.5f) Color.WHITE else Color.BLACK
        prefs.edit()
            .putInt(BubblePrefs.BUBBLE_RED, Color.red(next))
            .putInt(BubblePrefs.BUBBLE_GREEN, Color.green(next))
            .putInt(BubblePrefs.BUBBLE_BLUE, Color.blue(next))
            .putInt(BubblePrefs.BUBBLE_SATURATION, BubblePrefs.DEFAULT_SATURATION)
            .putInt(BubblePrefs.BUBBLE_CONTRAST, BubblePrefs.DEFAULT_CONTRAST)
            .putInt(BubblePrefs.BUBBLE_BRIGHTNESS, BubblePrefs.DEFAULT_BRIGHTNESS)
            .apply()
    }

    private fun applyBackground() {
        val background = prefs.getInt(BubblePrefs.APP_BACKGROUND, defaultBackground)
        val textColor = if (Color.luminance(background) < 0.5f) Color.WHITE else Color.BLACK
        root.setBackgroundColor(background)
        title.setTextColor(textColor)
        settingsButton.setTextColor(textColor)
        monochromeButton.setTextColor(textColor)
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val NOTIFICATION_REQUEST_CODE = 100
    }
}
