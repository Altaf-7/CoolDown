# Cooldown — Android Device Minimal Usage Enforcer

**Cooldown** is a minimal, zero-root Android app (Kotlin) that enforces a strict **30-minute usage / 5-minute cooldown** cycle at the OS level using Android's **Device Owner (MDM)** and **Lock Task (Kiosk) Mode** APIs.

Built and tested for **Android 16 (HyperOS 3)** without unlocking the bootloader or rooting.

---

## Features

- **OS-Level Enforcement (No Root Required):** Uses `DevicePolicyManager` and `startLockTask()` to lock the phone into a full-screen countdown during cooldown—disabling Home, Recents, Notifications, and Settings.
- **Tracks Actual Unlocked Usage:** Listens to `ACTION_USER_PRESENT` (unlock) and `ACTION_SCREEN_OFF` (lock) so glancing at the lock screen does not start the timer.
- **Anti-Loophole "Voluntary Break" Rule:** Locking the phone only resets the usage timer if it stays locked for at least the configured break threshold (e.g., 5 minutes). Quick lock/unlock taps resume the timer where it left off.
- **Safe Service Control:** Separate buttons to **Stop Service** (pauses tracking while keeping Device Owner active) and **Clear Device Owner** (protected by a confirmation dialog for uninstalling).
- **Tamper-Resistant:** While Device Owner is active, Android prevents uninstalling or force-stopping the app from Settings.

---

## Project Architecture

```text
app/src/main/
├── AndroidManifest.xml                  # Permissions, systemExempted service, & Device Admin receiver
├── res/xml/
│   └── device_admin_receiver.xml        # Declares force-lock Device Admin policy
└── java/com/example/cooldown/
    ├── AdminReceiver.kt                 # DeviceAdminReceiver hook bound by `dpm set-device-owner`
    ├── UsageTimerService.kt             # Persistent systemExempted foreground service tracking unlocked time
    ├── CooldownActivity.kt              # Full-screen Kiosk Mode countdown screen
    └── MainActivity.kt                  # Control UI (Start Service, Stop Service, Clear Device Owner)
```

---

## Configuration (Test vs. Production Timers)

Before building your final APK, update the timer constants in two files:

1. **`UsageTimerService.kt`**
   ```kotlin
   // Testing values:
   private val limitMillis = 15_000L            // 15 seconds
   private val minBreakToResetMillis = 5_000L   // 5 seconds (set to 0L for instant reset on lock)

   // Production values:
   private val limitMillis = 30 * 60 * 1000L          // 30 minutes
   private val minBreakToResetMillis = 5 * 60 * 1000L // 5 minutes
   ```

2. **`CooldownActivity.kt`**
   ```kotlin
   // Testing value:
   private val cooldownMillis = 10_000L         // 10 seconds

   // Production value:
   private val cooldownMillis = 5 * 60 * 1000L  // 5 minutes
   ```

---

## Build & Install

### Requirements
- Android Studio (Kotlin)
- `minSdk = 34` (configured in `app/build.gradle.kts`)
- Android Platform Tools (`adb`) on your PC

### Build & Push APK via Terminal
If **Install via USB** is restricted on HyperOS, build and push the APK manually:

```bash
.\gradlew assembleDebug
adb push app\build\outputs\apk\debug\app-debug.apk /sdcard/Download/
```

Open **File Manager → Downloads** on your phone and tap `app-debug.apk` to install.

---

## First-Time Setup: Granting Device Owner via ADB

> **Note:** Android requires **all accounts** to be temporarily removed from the device before granting Device Owner. You can sign back into all accounts immediately afterward.

### 1. Enable HyperOS Developer Toggles
In **Settings → Additional settings → Developer options**, enable:
- **USB debugging**
- **USB debugging (Security settings)** *(On HyperOS, this requires signing into a Xiaomi Account with an active SIM once to toggle on; it remains enabled after signing back out.)*

### 2. Remove All Accounts Temporarily
1. Go to **Settings → Additional settings → Accounts & sync** and remove all accounts (Google, Xiaomi, WhatsApp, etc.).
2. Ensure **Second Space**, **Dual Apps**, and **Work Profile** are disabled.
3. Verify zero accounts remain from your PC terminal:
   ```bash
   adb shell dumpsys account | findstr "Account {"
   ```
   *(This must return blank.)*

### 3. Activate Device Owner
Run from Android Studio's **Terminal**:

```bash
adb shell dpm set-device-owner com.example.cooldown/.AdminReceiver
```

Expected output:
```text
Success: Device owner set to package com.example.cooldown
```

### 4. Prevent HyperOS from Killing the Service
1. Sign back into your Google, Xiaomi, and other accounts.
2. Long-press the **Cooldown** app icon → **App info**:
    - **Autostart:** Turn **On**
    - **Battery:** Set to **No restrictions**
3. Open **Cooldown** and tap **Start Cooldown Service**.

---

## Updating & Uninstalling

### Updating the App (No ADB Needed)
Device Owner status persists across app updates. To update timers or code:
1. Run `.\gradlew assembleDebug` and push the new `app-debug.apk` to `/sdcard/Download/`.
2. Tap `app-debug.apk` on your phone and select **Update**.

### Pausing vs. Uninstalling
- **Pause temporarily:** Open the app and tap **Stop Cooldown Service (Keep Device Owner)**. You can tap **Start Cooldown Service** again anytime without redoing ADB setup.
- **Uninstall completely:** Open the app, tap **Clear Device Owner (Uninstall Only)**, confirm the dialog, and then uninstall the app normally from Android Settings.

---

## Safety Warning
Always test timer changes with short values (e.g., `15_000L` / `10_000L`) before deploying production values. If a Device Owner app enters an infinite lock loop without a working exit path, a **factory reset** is required to remove it.