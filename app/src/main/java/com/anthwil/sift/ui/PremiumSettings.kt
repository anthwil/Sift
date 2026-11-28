package com.anthwil.sift.ui

import android.app.Activity
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.BuildConfig
import com.anthwil.sift.SiftApp
import com.anthwil.sift.billing.PlanOption
import com.anthwil.sift.data.isPremium
import kotlinx.coroutines.launch

private val premiumFeatures = listOf(
    "Daily monitoring of all your emails, with alerts for new breaches",
    "Exactly which breaches you're in and what was exposed",
    "A step-by-step fix plan, a few tasks each week",
    "Private password leak checks",
    "Guided removal from people-search sites, with 90-day re-check reminders",
    "Account inventory and a monthly security report",
)

private fun PlanOption.label(): String {
    val per = if (period.endsWith("Y")) "year" else "month"
    return "$price / $per"
}

@Composable
fun PremiumScreen(onTour: () -> Unit) {
    val app = SiftApp.instance
    val ctx = LocalContext.current
    val state by app.store.state.collectAsStateWithLifecycle()
    val plans by app.billing.plans.collectAsStateWithLifecycle()
    val available by app.billing.available.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    ScrollPage {
        Text("Sift Premium", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        premiumFeatures.forEach { Text("•  $it") }
        if (!state.isPremium) OutlinedButton(onClick = onTour) { Text("Take the tour") }

        if (BuildConfig.UNLOCK_ALL) {
            SectionCard {
                Text("Tester build: every Premium feature is unlocked.", style = MaterialTheme.typography.titleMedium)
                Text("No subscription needed. This version is for testing only.", style = MaterialTheme.typography.bodyMedium)
            }
        } else if (state.isPremium) {
            SectionCard {
                Text("You're subscribed. Thank you!", style = MaterialTheme.typography.titleMedium)
                OutlinedButton(onClick = { openUrl(ctx, "https://play.google.com/store/account/subscriptions") }) {
                    Text("Manage subscription")
                }
            }
        } else if (!available || plans.isEmpty()) {
            Text(
                "Subscriptions aren't available right now. Make sure Sift was installed from Google Play and you're signed in.",
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            plans.forEach { p ->
                SectionCard {
                    Text(p.label(), style = MaterialTheme.typography.titleMedium)
                    if (p.period.endsWith("Y")) Text("Best value", color = MaterialTheme.colorScheme.primary)
                    Button(onClick = { (ctx as? Activity)?.let { app.billing.launch(it, p) } }) {
                        Text(if (p.trialDays > 0) "Start ${p.trialDays}-day free trial" else "Subscribe")
                    }
                    if (p.trialDays > 0) Text(
                        "Free for ${p.trialDays} days, then ${p.label()}. Cancel any time in Google Play before the trial ends and you won't be charged.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        TextButton(onClick = { scope.launch { app.billing.refresh() } }) { Text("Restore purchases") }

        if (BuildConfig.DEBUG) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Developer unlock (debug builds only)", Modifier.weight(1f))
                Switch(state.devPremium, { v -> scope.launch { app.store.update { it.copy(devPremium = v) } } })
            }
        }
    }
}

@Composable
fun SettingsScreen() {
    val app = SiftApp.instance
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirm by remember { mutableStateOf(false) }

    ScrollPage {
        SectionCard {
            SectionTitle("Your privacy")
            Text("Everything Sift knows is stored only on this phone. There are no accounts and no Sift servers.")
            Text("Emails are sent directly from your phone to XposedOrNot.com to search breaches. Password checks send only a partial hash to Have I Been Pwned. Your password never leaves the phone.",
                style = MaterialTheme.typography.bodyMedium)
        }
        SectionCard {
            SectionTitle("Data sources")
            TextButton(onClick = { openUrl(ctx, "https://xposedornot.com") }) { Text("Breach data: XposedOrNot") }
            TextButton(onClick = { openUrl(ctx, "https://haveibeenpwned.com/Passwords") }) { Text("Password checks: Have I Been Pwned") }
        }
        // TODO: host a privacy policy (required by Google Play) and link it here.
        OutlinedButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Delete all my data", color = MaterialTheme.colorScheme.error)
        }
        Text("Sift ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
    }

    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Delete all data?") },
        text = { Text("This removes your emails, plan progress, and saved info from this phone. Your subscription isn't affected.") },
        confirmButton = { TextButton(onClick = { confirm = false; scope.launch { app.store.deleteAll() } }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
    )
}
