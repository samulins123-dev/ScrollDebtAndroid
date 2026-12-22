package com.scrolldebt.app

import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class AlertActivity : AppCompatActivity() {

    private var timer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val appLabel = intent.getStringExtra(EXTRA_APP_LABEL) ?: "YouTube"
        val exercise = Catalog.exercises.firstOrNull { it.id == Prefs.exerciseId(this) } ?: Catalog.exercises.first()
        val amount = Prefs.amount(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#111216"))
            setPadding(48, 48, 48, 48)
        }

        root.addView(TextView(this).apply {
            text = "Время в $appLabel истекло"
            textSize = 18f
            setTextColor(Color.parseColor("#FF6B5C"))
            gravity = Gravity.CENTER
        })

        root.addView(TextView(this).apply {
            text = "Пора сделать ${exercise.label.lowercase()}"
            textSize = 30f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 12)
        })

        val counter = TextView(this).apply {
            text = "$amount ${exercise.unit}"
            textSize = 64f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 48)
        }
        root.addView(counter)

        if (exercise.timed) {
            root.addView(Button(this).apply {
                text = "Начать отсчёт"
                textSize = 18f
                setBackgroundColor(Color.parseColor("#D93829"))
                setTextColor(Color.WHITE)
                setOnClickListener {
                    isEnabled = false
                    timer = object : CountDownTimer(amount * 1000L, 1000L) {
                        override fun onTick(ms: Long) {
                            counter.text = "${ms / 1000} ${exercise.unit}"
                        }

                        override fun onFinish() {
                            finish()
                        }
                    }.start()
                }
            })
        }

        root.addView(Button(this).apply {
            text = "Я сделал"
            textSize = 18f
            setBackgroundColor(Color.parseColor("#1F8A4C"))
            setTextColor(Color.WHITE)
            setOnClickListener { finish() }
        })

        setContentView(root)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_APP_LABEL = "app_label"
    }
}
