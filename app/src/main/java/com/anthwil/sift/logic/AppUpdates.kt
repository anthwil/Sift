package com.anthwil.sift.logic

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri

data class AppStatus(
    val packageName: String,
    val name: String,
    val emoji: String,
    val daysSinceUpdate: Long,
    val version: String,
) {
    val stale get() = daysSinceUpdate > AppUpdates.STALE_DAYS
}

/**
 * Checks when popular apps were last updated. Android doesn't let one app see
 * another app's pending updates, so "not updated in a while" is the signal.
 * Only the packages listed here (and in the manifest's <queries>) are visible to Sift.
 */
object AppUpdates {
    const val STALE_DAYS = 60L

    private data class Watched(val name: String, val emoji: String, val packages: List<String>)

    private val watched = listOf(
        Watched("Facebook", "👍", listOf("com.facebook.katana")),
        Watched("Instagram", "📸", listOf("com.instagram.android")),
        Watched("TikTok", "🎵", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")),
        Watched("Gmail", "📧", listOf("com.google.android.gm")),
    )

    /** Installed watched apps only. */
    fun check(ctx: Context): List<AppStatus> {
        val pm = ctx.packageManager
        val now = System.currentTimeMillis()
        return watched.mapNotNull { w ->
            w.packages.firstNotNullOfOrNull { pkg ->
                try {
                    @Suppress("DEPRECATION")
                    val info = pm.getPackageInfo(pkg, 0)
                    AppStatus(pkg, w.name, w.emoji, (now - info.lastUpdateTime) / 86_400_000L, info.versionName ?: "")
                } catch (_: PackageManager.NameNotFoundException) { null }
            }
        }
    }

    fun ageText(days: Long): String = when {
        days < 1 -> "Updated today"
        days == 1L -> "Updated yesterday"
        days < 30 -> "Updated $days days ago"
        days < 60 -> "Updated about a month ago"
        days < 365 -> "Not updated in ${days / 30} months"
        else -> "Not updated in over a year"
    }

    /** Opens the app's Play Store page, where the Update button is. */
    fun openInPlayStore(ctx: Context, pkg: String) {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { ctx.startActivity(market) } catch (_: Exception) {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    /** Opens the Play Store app (for turning on automatic updates). */
    fun openPlayStore(ctx: Context) {
        val launch = ctx.packageManager.getLaunchIntentForPackage("com.android.vending")
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store"))
        ctx.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
