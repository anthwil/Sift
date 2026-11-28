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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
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
        // Greeting
        Column(Modifier.padding(horizontal = 4.dp)) {
            Text(greeting(), style = MaterialTheme.typography.headlineSmall)
            Text("Let's keep your info safe.", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
        }

        // Score hero
        Box(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0E7C6B), Color(0xFF2BB39A), Color(0xFF7FD8C3))))
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Your security score", style = MaterialTheme.typography.titleMedium, color = Color.White)
                if (!hasResults) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { 0f }, modifier = Modifier.size(104.dp), strokeWidth = 10.dp,
                                color = Color.White, trackColor = Color.White.copy(alpha = 0.25f),
                            )
                            Icon(Icons.Rounded.Shield, null, Modifier.size(40.dp), tint = Color.White)
                        }
                        Text(
                            "Check your email to see your score",
                            Modifier.padding(start = 16.dp), color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Button(
                        onClick = onEmails, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0E7C6B)),
                    ) { Text("Check my email") }
                } else {
                    val p = Score.parts(state, device)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { p.score / 100f }, modifier = Modifier.size(104.dp), strokeWidth = 10.dp,
                                color = Color.White, trackColor = Color.White.copy(alpha = 0.25f),
                                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
                            )
                            Text("${p.score}", style = MaterialTheme.typography.displaySmall, color = Color.White)
                        }
                        Column(Modifier.padding(start = 16.dp)) {
                            Text(
                                when {
                                    p.score >= 85 -> "You're in great shape! 🎉"
                                    p.score >= 60 -> "Nice progress! 💪"
                                    else -> "Let's raise this together 🌱"
                                },
                                style = MaterialTheme.typography.titleMedium, color = Color.White,
                            )
                            Text(
                                when {
                                    p.score >= 85 -> "Sift is keeping watch."
                                    p.score >= 60 -> "A few more steps to go."
                                    else -> "Small steps add up fast."
                                },
                                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScorePart("✅", "Steps", "${p.stepsDone}/${p.stepsTotal}", Modifier.weight(1f))
                        ScorePart("📱", "Phone", "${p.phoneOk}/${p.phoneTotal}", Modifier.weight(1f))
                        ScorePart("👤", "Accounts",
                            if (p.accountTotal == 0) "—" else "${p.accountPoints}/${p.accountTotal}", Modifier.weight(1f))
                    }
                }
            }
        }

        if (hasResults) {
            val breaches = state.allBreaches
            val open = FixPlan.build(state).filter { it.id !in state.completedTasks }
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Email, colors.secondaryContainer, colors.secondary)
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
                    Text("👉 Next up", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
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
                "Get a simple plan to fix every leak, alerts for new leaks, password and phone checks, and help removing your info from people-search sites.",
                onPremium,
                onTour,
            )
        }
    }
}

@Composable
private fun ScorePart(emoji: String, label: String, value: String, modifier: Modifier = Modifier) {
    Surface(color = Color.White.copy(alpha = 0.18f), shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(vertical = 10.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(emoji)
            Text(value, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
        }
    }
}

private fun greeting(): String = when (java.time.LocalTime.now().hour) {
    in 5..11 -> "Good morning 👋"
    in 12..16 -> "Good afternoon 👋"
    else -> "Good evening 👋"
}
