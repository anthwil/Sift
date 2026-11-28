package com.anthwil.sift.logic

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DeviceResult(
    val id: String,
    /** Plain-language title that reads as good news or a to-do. */
    val title: String,
    val ok: Boolean,
    val detail: String,
    val settingsAction: String,
    val howTo: List<String> = emptyList(),
    val minutes: Int = 0,
    val buttonLabel: String = "Fix it",
)

/** Checks that run entirely on the phone. No network, no cost. Written in plain language. */
object DeviceCheck {
    /** Not in the public SDK, but most phones support it. openSettings() falls back to Settings. */
    const val SYSTEM_UPDATE = "android.settings.SYSTEM_UPDATE_SETTINGS"

    fun run(ctx: Context): List<DeviceResult> {
        val cr = ctx.contentResolver
        val results = mutableListOf<DeviceResult>()

        val secure = ctx.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        results += DeviceResult(
            "screen-lock",
            if (secure) "Your screen lock is on" else "Add a screen lock",
            secure,
            if (secure) "Only you can open this phone."
            else "Right now, anyone who picks up your phone can open it and see your messages and accounts.",
            Settings.ACTION_SECURITY_SETTINGS,
            listOf(
                "Tap \"Fix it\" to open your phone's security settings.",
                "Tap \"Screen lock\".",
                "Choose PIN (6 numbers is a good choice) and follow the steps.",
                "Tip: you can also add your fingerprint so unlocking stays quick.",
            ),
            2,
        )

        val patchAge = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(Build.VERSION.SECURITY_PATCH), LocalDate.now())
        }.getOrNull()
        val patchOk = patchAge != null && patchAge <= 90
        results += DeviceResult(
            "patch",
            if (patchOk) "Your phone is up to date" else "Install the latest update",
            patchOk,
            when {
                patchAge == null -> "We couldn't tell when your phone last updated. It's worth checking."
                patchOk -> "You have recent safety fixes."
                else -> "Your phone hasn't had a safety update in about ${patchAge / 30} months. Updates fix holes scammers use."
            },
            SYSTEM_UPDATE,
            listOf(
                "Tap \"Update now\". It opens your phone's update screen.",
                "If you see the main Settings page instead, tap \"System\" or \"Software update\".",
                "Tap \"Check for update\" (or \"Download and install\").",
                "If an update is ready, plug in your phone and tap Install. It may restart, which is normal.",
            ),
            15,
            "Update now",
        )

        val osOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        results += DeviceResult(
            "os",
            if (osOk) "Your phone still gets safety features" else "Your phone is getting older",
            osOk,
            if (osOk) "Android ${Build.VERSION.RELEASE} is recent enough."
            else "Android ${Build.VERSION.RELEASE} may no longer get safety fixes. Consider a newer phone when you can.",
            Settings.ACTION_SETTINGS,
        )

        val devOn = Settings.Global.getInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        results += DeviceResult(
            "dev-options",
            if (devOn) "Turn off advanced settings" else "Advanced settings are off",
            !devOn,
            if (devOn) "A hidden menu for app makers (\"Developer options\") is turned on. Most people don't need it."
            else "Good. These are only for app makers.",
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
            listOf(
                "Tap \"Fix it\" to open Developer options.",
                "Turn off the switch at the very top of the page.",
            ),
            1,
        )

        val adbOn = Settings.Global.getInt(cr, Settings.Global.ADB_ENABLED, 0) == 1
        results += DeviceResult(
            "usb-debug",
            if (adbOn) "Turn off computer access" else "Computer access is off",
            !adbOn,
            if (adbOn) "A setting called \"USB debugging\" lets a computer plugged into your phone control it."
            else "Good. A plugged-in computer can't control your phone.",
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
            listOf(
                "Tap \"Fix it\" to open Developer options.",
                "Find \"USB debugging\" and turn it off.",
            ),
            1,
        )

        return results
    }
}
