package com.example.cooldown

import android.app.*
import android.content.*
import android.content.pm.ServiceInfo
import android.os.*

class UsageTimerService : Service() {

    companion object {
        @Volatile
        var isInCooldown = false
    }

    // Production values: limitMillis = 30 * 60 * 1000L (30 mins), minBreakToResetMillis = 5 * 60 * 1000L (5 mins)
    // Test values below: 15s use, 5s lock required to reset (set minBreakToResetMillis = 0L for instant reset on lock)
    private val limitMillis = 30 * 60 * 1000L
    private val minBreakToResetMillis = 5 * 60 * 1000L

    private var accumulatedMillis = 0L
    private var isUnlocked = true
    private var lockedAtTime = 0L
    private val handler = Handler(Looper.getMainLooper())

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (isUnlocked && !isInCooldown) {
                accumulatedMillis += 1000L
                if (accumulatedMillis >= limitMillis) {
                    accumulatedMillis = 0L
                    isInCooldown = true
                    launchCooldown()
                }
            }
            handler.postDelayed(this, 1000L)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isUnlocked = false
                    lockedAtTime = SystemClock.elapsedRealtime()
                    if (minBreakToResetMillis == 0L) {
                        accumulatedMillis = 0L
                    }
                }
                Intent.ACTION_USER_PRESENT -> {
                    // Fires only when the user actually unlocks the phone
                    if (lockedAtTime > 0L) {
                        val lockedDuration = SystemClock.elapsedRealtime() - lockedAtTime
                        if (lockedDuration >= minBreakToResetMillis) {
                            accumulatedMillis = 0L
                        }
                        lockedAtTime = 0L
                    }
                    isUnlocked = true
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isInCooldown = false
        startForegroundNotification()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter)
        handler.post(tickRunnable)
    }

    private fun launchCooldown() {
        val intent = Intent(this, CooldownActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    private fun startForegroundNotification() {
        val channelId = "cooldown_timer"
        val channel = NotificationChannel(channelId, "Usage Timer", NotificationManager.IMPORTANCE_LOW)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Cooldown Active")
            .setContentText("Tracking unlocked screen time")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .build()

        startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        isInCooldown = false
        handler.removeCallbacks(tickRunnable)
        unregisterReceiver(screenReceiver)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}