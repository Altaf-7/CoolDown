package com.example.cooldown

import android.app.Activity
import android.app.AlertDialog
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(64, 200, 64, 64)
        }

        val startBtn = Button(this).apply {
            text = "Start Cooldown Service"
            setOnClickListener {
                startForegroundService(Intent(this@MainActivity, UsageTimerService::class.java))
                Toast.makeText(this@MainActivity, "Service Started", Toast.LENGTH_SHORT).show()
            }
        }

        val stopBtn = Button(this).apply {
            text = "Stop Cooldown Service (Keep Device Owner)"
            setOnClickListener {
                stopService(Intent(this@MainActivity, UsageTimerService::class.java))
                Toast.makeText(this@MainActivity, "Service Stopped (Device Owner Kept)", Toast.LENGTH_SHORT).show()
            }
        }

        val clearOwnerBtn = Button(this).apply {
            text = "Clear Device Owner (Uninstall Only)"
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Remove Device Owner?")
                    .setMessage("Only do this if you want to uninstall the app. Re-enabling requires removing accounts and running ADB.")
                    .setPositiveButton("Yes, Remove") { _, _ ->
                        stopService(Intent(this@MainActivity, UsageTimerService::class.java))
                        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                        if (dpm.isDeviceOwnerApp(packageName)) {
                            dpm.clearDeviceOwnerApp(packageName)
                            Toast.makeText(this@MainActivity, "Device Owner Removed", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this@MainActivity, "App is not Device Owner", Toast.LENGTH_SHORT).show()
                        }
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
            }
        }

        layout.addView(startBtn)
        layout.addView(stopBtn)
        layout.addView(clearOwnerBtn)
        setContentView(layout)
    }
}