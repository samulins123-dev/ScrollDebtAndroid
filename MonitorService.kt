package com.scrolldebt.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

class MonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var openedAt: Long? = null
    private var closedAt: Long? = null
    private var spentMs: Long = 0L
    private var lastAppLabel: String = "YouTube"
    private var lastPackage: String? = null

    private val tick = object : Runnable {
        override fun run() {
            checkForegroundApp()
            handler.postDelayed(this, POLL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIF_ID, buildNotification("Отслеживание активно"))
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_RESET) {
            openedAt = null
            closedAt = null
            spentMs = 0L
        }
        return START_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun checkForegroundApp() {
        val pkg = queryTopPackage() ?: lastPackage
        lastPackage = pkg

        val selectedIds = Prefs.selectedApps(this)
        val matched = Catalog.apps.firstOrNull { it.id in selectedIds && it.packageName == pkg }
        val now = System.currentTimeMillis()

        if (matched != null) {
            lastAppLabel = matched.label
            if (openedAt == null) {
                val resume = closedAt != null && (now - closedAt!!) <= PAUSE_MS
                if (!resume) spentMs = 0L
                openedAt = now
                closedAt = null
            }
            val elapsed = spentMs + (now - openedAt!!)
            val limitMs = Prefs.minutes(this) * 60_000L
            if (elapsed >= limitMs) {
                openedAt = null
                closedAt = null
                spentMs = 0L
                openFullscreenAlert(matched.label)
            }
        } else {
            if (openedAt != null) {
                spentMs += (now - openedAt!!)
                openedAt = null
                closedAt = now
            }
        }
    }

    private fun queryTopPackage(): String? {
        val usm = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val events = usm.queryEvents(end - 15_000L, end)
        val event = UsageEvents.Event()
        var current: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                current = event.packageName
            }
        }
        return current
    }

    private fun openFullscreenAlert(appLabel: String) {
        val intent = Intent(this, AlertActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(AlertActivity.EXTRA_APP_LABEL, appLabel)
        }
        startActivity(intent)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Скролл-долг", NotificationManager.IMPORTANCE_LOW)
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Скролл-долг")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "scroll_debt_monitor"
        private const val NOTIF_ID = 1001
        private const val POLL_MS = 2_000L
        private const val PAUSE_MS = 30_000L
        const val ACTION_RESET = "com.scrolldebt.app.RESET"
    }
}
