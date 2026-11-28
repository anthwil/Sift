package com.anthwil.sift.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.allBreaches
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.DeviceCheck
import com.anthwil.sift.logic.FixPlan
import com.anthwil.sift.logic.Score

@Composable
fun HomeScreen(onEmails: () -> Unit, onPlan: () -> Unit, onPremium: () -> Unit, onTour: () -> Unit, onTools: () -> Unit = {}) {
    val ctx = LocalContext.current
    val state by SiftApp.instance.store.state.collectAsStateWithLifecycle()
    val device = remember { DeviceCheck.run(ctx) }
    val colors = MaterialTheme.colorScheme
    val hasResults = state.emails.isNotEmpty()

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        SectionCard {
            Text("Your security score", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (!hasResults) {
                // No meaningful score until we know about their breaches.
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { 0f }, modifier = Modifier.size(140.dp), strokeWidth = 12.dp,
                        trackColor = colors.surfaceContainer,
                    )
                    Icon(Icons.Rounded.Shield, null, Modifier.size(48.dp), tint = colors.primary)
                }
                Text("Check your email to get your score.", Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge)
                Button(onClick = onEmails, modifier = Modifier.fillMaxWidth()) { Text("Check my email") }
            } else {
                val p = Score.parts(state, device)
                val ringColor = when {
                    p.score >= 85 -> colors.primary
                    p.score >= 60 -> colors.secondary
                    else -> colors.tertiary
                }
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { p.score / 100f }, modifier = Modifier.size(140.dp), strokeWidth = 12.dp,
                        color = ringColor, trackColor = colors.surfaceContainer,
                    )
                    Text("${p.score}", style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold)
                }
                Text(
                    when {
                        p.score >= 85 -> "You're in great shape. Keep it up!"
                        p.score >= 60 -> "Nice progress. A few steps left."
                        else -> "Let's raise this together. Start with your plan."
                    },
                    Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ScorePart(Icons.Rounded.CheckCircle, "Steps", "${p.stepsDone}/${p.stepsTotal}", Modifier.weight(1f))
                    ScorePart(Icons.Rounded.PhoneAndroid, "Phone", "${p.phoneOk}/${p.phoneTotal}", Modifier.weight(1f))
                    ScorePart(
                        Icons.Rounded.ManageAccounts, "Accounts",
                        if (p.accountTotal == 0) "—" else "${p.accountPoints}/${p.accountTotal}", Modifier.weight(1f),
                    )
                }
            }
        }

        if (hasResults) {
            val breaches = state.allBreaches
            val open = FixPlan.build(state).filter { it.id !in state.completedTasks }
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(40.dp).background(colors.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Email, null, tint = colors.primary)
                    }
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(
                            "${breaches.size} ${if (breaches.size == 1) "breach" else "breaches"} across " +
                                "${state.emails.size} ${if (state.emails.size == 1) "email" else "emails"}",
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text("${open.size} ${if (open.size == 1) "step" else "steps"} left in your plan",
                            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
                if (state.isPremium && open.isNotEmpty()) {
                    Text("Next up", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                    Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(16.dp)) {
                        Text(open.first().title, Modifier.fillMaxWidth().padding(12.dp), fontWeight = FontWeight.SemiBold)
                    }
                }
                OutlinedButton(onClick = if (state.isPremium) onPlan else onEmails, modifier = Modifier.fillMaxWidth()) {
                    Text(if (state.isPremium) "Open my plan" else "See my results")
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

@Composable
private fun ScorePart(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, Modifier.size(20.dp), tint = colors.primary)
            Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        }
    }
}
