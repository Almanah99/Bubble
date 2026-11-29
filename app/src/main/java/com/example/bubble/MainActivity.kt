package com.example.bubble

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private lateinit var root: LinearLayout
    private lateinit var title: TextView
    private lateinit var colorLabel: TextView
    private lateinit var settingsButton: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("BubblePrefs", Context.MODE_PRIVATE)

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(40, 40, 40, 40)
        }

        title = TextView(this).apply {
            text = "Настройка Bubble"
            textSize = 20f
            gravity = Gravity.CENTER
        }

        settingsButton = TextView(this).apply {
            text = "⚙"
            textSize = 24f
            setPadding(24, 0, 0, 0)
            contentDescription = "Цвет фона приложения"
            setOnClickListener { showBackgroundColorDialog() }
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            title,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        header.addView(settingsButton)
        root.addView(header)

        val btnOverlay = Button(this).apply {
            text = "1. Разрешить показ поверх окон"
            setOnClickListener {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }
        root.addView(btnOverlay)

        val btnAccessibility = Button(this).apply {
            text = "2. Включить службу уведомлений"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        root.addView(btnAccessibility)

        colorLabel = TextView(this).apply {
            text = "\nВыберите цвет фона пузырька:"
            setPadding(0, 40, 0, 20)
        }
        root.addView(colorLabel)

        val colors = mapOf(
            "Зеленый (WhatsApp)" to Color.parseColor("#25D366"),
            "Синий (Telegram)" to Color.parseColor("#0088cc"),
            "Красный" to Color.parseColor("#FF3B30"),
            "Фиолетовый" to Color.parseColor("#6200EE")
        )

        for ((name, colorVal) in colors) {
            val btnColor = Button(this).apply {
                text = name
                setOnClickListener {
                    prefs.edit().putInt("bubble_color", colorVal).apply()
                    Toast.makeText(
                        this@MainActivity,
                        "Цвет сохранен: $name",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            root.addView(btnColor)
        }

        setContentView(root)
        applyBackground()
    }

    private fun showBackgroundColorDialog() {
        val colors = linkedMapOf(
            "Чёрный (Material)" to DEFAULT_BACKGROUND,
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
                    .putInt(PREF_APP_BACKGROUND, colors.getValue(names[which]))
                    .apply()
                applyBackground()
            }
            .show()
    }

    private fun applyBackground() {
        val background = prefs.getInt(PREF_APP_BACKGROUND, DEFAULT_BACKGROUND)
        val textColor = if (Color.luminance(background) < 0.5f) Color.WHITE else Color.BLACK
        root.setBackgroundColor(background)
        title.setTextColor(textColor)
        colorLabel.setTextColor(textColor)
        settingsButton.setTextColor(textColor)
    }

    companion object {
        private const val PREF_APP_BACKGROUND = "app_bg_color"
        private val DEFAULT_BACKGROUND = Color.parseColor("#121212")
    }
}
