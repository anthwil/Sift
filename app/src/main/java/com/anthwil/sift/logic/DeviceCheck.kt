package com.anthwil.sift.logic

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DeviceResult(
    val id: String,
    val title: String,
    val ok: Boolean,
    val detail: String,
    val settingsAction: String,
)

/** Checks that run entirely on the phone. No network, no cost. */
object DeviceCheck {
    fun run(ctx: Context): List<DeviceResult> {
        val cr = ctx.contentResolver
        val results = mutableListOf<DeviceResult>()

        val secure = ctx.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
        results += DeviceResult("screen-lock", "Screen lock",
            secure,
            if (secure) "Your phone is protected by a PIN, pattern, or password."
            else "Anyone who picks up your phone can open it. Set a PIN or password.",
            Settings.ACTION_SECURITY_SETTINGS)

        val patchAge = runCatching {
            ChronoUnit.DAYS.between(LocalDate.parse(Build.VERSION.SECURITY_PATCH), LocalDate.now())
        }.getOrNull()
        val patchOk = patchAge != null && patchAge <= 90
        results += DeviceResult("patch", "Security updates",
            patchOk,
            when {
                patchAge == null -> "Couldn't read your security patch date."
                patchOk -> "Security patch from ${Build.VERSION.SECURITY_PATCH}. Up to date."
                else -> "Your last security patch is $patchAge days old. Check Settings > System > Software update."
            },
            Settings.ACTION_SETTINGS)

        val osOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        results += DeviceResult("os", "Android version",
            osOk,
            if (osOk) "Android ${Build.VERSION.RELEASE} still gets security features."
            else "Android ${Build.VERSION.RELEASE} is old and may no longer get security fixes.",
            Settings.ACTION_SETTINGS)

        val devOn = Settings.Global.getInt(cr, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        results += DeviceResult("dev-options", "Developer options",
            !devOn,
            if (devOn) "Developer options are on. Turn them off unless you need them."
            else "Off. Good.",
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)

        val adbOn = Settings.Global.getInt(cr, Settings.Global.ADB_ENABLED, 0) == 1
        results += DeviceResult("usb-debug", "USB debugging",
            !adbOn,
            if (adbOn) "USB debugging is on, which lets a connected computer control your phone. Turn it off in Developer options."
            else "Off. Good.",
            Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)

        return results
    }
}
