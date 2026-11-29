package com.example.bubble

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.app.Activity

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setPadding(40, 40, 40, 40)
        }

        val title = TextView(this).apply {
            text = "Настройка Bubble"
            textSize = 20f
            setPadding(0, 0, 0, 30)
            gravity = android.view.Gravity.CENTER
        }
        layout.addView(title)

        val btnOverlay = Button(this).apply {
            text = "1. Разрешить показ поверх окон"
            setOnClickListener {
                val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                startActivity(intent)
            }
        }
        layout.addView(btnOverlay)

        val btnAccessibility = Button(this).apply {
            text = "2. Включить службу уведомлений"
            setOnClickListener {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                startActivity(intent)
            }
        }
        layout.addView(btnAccessibility)

        val lblColor = TextView(this).apply {
            text = "\nВыберите цвет фона пузырька:"
            setPadding(0, 40, 0, 20)
        }
        layout.addView(lblColor)

        val prefs = getSharedPreferences("BubblePrefs", Context.MODE_PRIVATE)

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
                    Toast.makeText(this@MainActivity, "Цвет сохранен: $name", Toast.LENGTH_SHORT).show()
                }
            }
            layout.addView(btnColor)
        }

        setContentView(layout)
    }
}
