package com.scrolldebt.app

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }

        val scroll = ScrollView(this).apply { setBackgroundColor(Color.parseColor("#F6F5F1")) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 56, 48, 56)
        }
        scroll.addView(root)

        root.addView(TextView(this).apply {
            text = "Скролл-долг"
            textSize = 26f
            setTextColor(Color.parseColor("#1D1D1F"))
        })

        statusText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#6E6E73"))
            setPadding(0, 8, 0, 24)
        }
        root.addView(statusText)

        // Разрешения
        root.addView(Button(this).apply {
            text = "1. Разрешить доступ к статистике"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            }
        })
        root.addView(Button(this).apply {
            text = "2. Разрешить показ поверх окон"
            setOnClickListener {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName"),
                    )
                )
            }
        })

        // Выбор приложений
        root.addView(TextView(this).apply {
            text = "За чем следить (можно несколько):"
            textSize = 16f
            setTextColor(Color.parseColor("#1D1D1F"))
            setPadding(0, 32, 0, 12)
        })
        val currentApps = Prefs.selectedApps(this).toMutableSet()
        Catalog.apps.forEach { app ->
            root.addView(CheckBox(this).apply {
                text = app.label
                isChecked = app.id in currentApps
                setOnCheckedChangeListener { _, checked ->
                    if (checked) currentApps.add(app.id) else currentApps.remove(app.id)
                    Prefs.setSelectedApps(this@MainActivity, currentApps)
                }
            })
        }

        // Интервал
        root.addView(TextView(this).apply {
            text = "Интервал (минут подряд):"
            textSize = 16f
            setPadding(0, 24, 0, 4)
        })
        val minutesInput = EditText(this).apply {
            setText(Prefs.minutes(this@MainActivity).toString())
        }
        root.addView(minutesInput)

        // Упражнение
        root.addView(TextView(this).apply {
            text = "Упражнение:"
            textSize = 16f
            setPadding(0, 20, 0, 4)
        })
        val amountInput = EditText(this).apply {
            setText(Prefs.amount(this@MainActivity).toString())
        }
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                Catalog.exercises.map { "${it.label} (${it.unit})" },
            )
            val idx = Catalog.exercises.indexOfFirst { it.id == Prefs.exerciseId(this@MainActivity) }.coerceAtLeast(0)
            setSelection(idx)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                    val ex = Catalog.exercises[pos]
                    Prefs.setExerciseId(this@MainActivity, ex.id)
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        root.addView(spinner)

        root.addView(TextView(this).apply {
            text = "Количество (раз / сек):"
            textSize = 16f
            setPadding(0, 20, 0, 4)
        })
        root.addView(amountInput)

        // Автозагрузка
        root.addView(Switch(this).apply {
            text = "Автозапуск после перезагрузки"
            isChecked = Prefs.autostart(this@MainActivity)
            setPadding(0, 28, 0, 28)
            setOnCheckedChangeListener { _, checked ->
                Prefs.setAutostart(this@MainActivity, checked)
            }
        })

        // Запуск / сохранение
        root.addView(Button(this).apply {
            text = "Сохранить и запустить"
            setBackgroundColor(Color.parseColor("#1F8A4C"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                Prefs.setMinutes(this@MainActivity, minutesInput.text.toString().toIntOrNull() ?: 5)
                Prefs.setAmount(this@MainActivity, amountInput.text.toString().toIntOrNull() ?: 5)
                startMonitor()
                updateStatus()
            }
        })

        root.addView(Button(this).apply {
            text = "Проверить экран"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, AlertActivity::class.java))
            }
        })

        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun startMonitor() {
        ContextCompat.startForegroundService(this, Intent(this, MonitorService::class.java))
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun updateStatus() {
        val usage = if (hasUsageAccess()) "OK" else "нет"
        val overlay = if (Settings.canDrawOverlays(this)) "OK" else "нет"
        statusText.text = "Доступ к статистике: $usage · Поверх окон: $overlay"
    }
}
