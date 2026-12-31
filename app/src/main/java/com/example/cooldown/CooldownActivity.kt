package com.example.cooldown

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Color
import android.os.*
import android.view.Gravity
import android.widget.TextView

class CooldownActivity : Activity() {

    private val cooldownMillis = 5 * 60 * 1000L // Change to 5 * 60 * 1000L (5 mins)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tv = TextView(this).apply {
            setBackgroundColor(Color.BLACK)
            setTextColor(Color.WHITE)
            textSize = 28f
            gravity = Gravity.CENTER
        }
        setContentView(tv)

        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(this, AdminReceiver::class.java)

        if (dpm.isDeviceOwnerApp(packageName)) {
            dpm.setLockTaskPackages(admin, arrayOf(packageName))
            startLockTask()
        }

        object : CountDownTimer(cooldownMillis, 1000L) {
            override fun onTick(ms: Long) {
                val mins = (ms / 1000) / 60
                val secs = (ms / 1000) % 60
                tv.text = String.format("Cooldown\n%02d:%02d", mins, secs)
            }

            override fun onFinish() {
                UsageTimerService.isInCooldown = false
                try { stopLockTask() } catch (_: Exception) {}
                finish()
            }
        }.start()
    }

    override fun onDestroy() {
        UsageTimerService.isInCooldown = false
        super.onDestroy()
    }
}