package com.anthwil.sift.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.allBreaches
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.DeviceCheck
import com.anthwil.sift.logic.FixPlan
import com.anthwil.sift.logic.Score

@Composable
fun HomeScreen(onEmails: () -> Unit, onPlan: () -> Unit, onPremium: () -> Unit, onTour: () -> Unit) {
    val ctx = LocalContext.current
    val state by SiftApp.instance.store.state.collectAsStateWithLifecycle()
    val device = remember { DeviceCheck.run(ctx) }
    val score = Score.compute(state, device)
    val breaches = state.allBreaches
    val openTasks = FixPlan.build(state).count { it.id !in state.completedTasks }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionCard {
            Text("Security score", style = MaterialTheme.typography.titleMedium)
            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { score / 100f },
                    modifier = Modifier.size(140.dp),
                    strokeWidth = 12.dp,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
                Text("$score", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
            }
            Text(
                when {
                    score >= 85 -> "Strong. Keep monitoring."
                    score >= 60 -> "Getting there. A few tasks left."
                    else -> "You're exposed. Your plan shows what to fix first."
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        SectionCard {
            SectionTitle("Your exposure")
            if (state.emails.isEmpty()) {
                Text("Check an email to see which data breaches it's been in.")
                Button(onClick = onEmails) { Text("Check my email") }
            } else {
                Text("${breaches.size} ${if (breaches.size == 1) "breach" else "breaches"} across ${state.emails.size} ${if (state.emails.size == 1) "email" else "emails"}")
                Text("$openTasks ${if (openTasks == 1) "step" else "steps"} in your plan", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton(onClick = if (state.isPremium) onPlan else onPremium) {
                    Text(if (state.isPremium) "Open my plan" else "See what to fix")
                }
            }
        }

        if (!state.isPremium) {
            PremiumLock(
                "Get alerts for new breaches, a step-by-step fix plan, password checks, and help removing yourself from people-search sites.",
                onPremium,
                onTour,
            )
        }
    }
}
