package com.anthwil.sift.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class Slide(val title: String, val subtitle: String, val preview: @Composable () -> Unit)

/** Small label so nobody mistakes demo data for their own results. */
@Composable
private fun ExampleTag() {
    Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = RoundedCornerShape(50)) {
        Text("Example", Modifier.padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BreachesPreview() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("you@example.com", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
            ExampleTag()
        }
        Text("Found in 3 breaches", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
        listOf(
            "ShopMart (2024)" to listOf("Email addresses", "Passwords", "Phone numbers"),
            "FitTrack (2022)" to listOf("Email addresses", "Dates of birth"),
            "StreamBox (2019)" to listOf("Email addresses", "Physical addresses"),
        ).forEach { (name, data) ->
            HorizontalDivider()
            Text(name, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                data.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
            }
        }
    }
}

@Composable
private fun PlanPreview() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("This week")
            Spacer(Modifier.weight(1f))
            ExampleTag()
        }
        listOf(
            Triple("Change your ShopMart password", "Your password was leaked. Change it everywhere you reused it.", true),
            Triple("Set a port-out PIN with your carrier", "Blocks SIM-swap scams that steal your 2FA codes.", false),
            Triple("Let your apps update themselves", "Updates fix safety holes automatically.", false),
        ).forEach { (title, detail, done) ->
            Row(verticalAlignment = Alignment.Top) {
                Checkbox(checked = done, onCheckedChange = null, modifier = Modifier.padding(top = 4.dp, end = 8.dp))
                Column {
                    Text(title, fontWeight = FontWeight.SemiBold, textDecoration = if (done) TextDecoration.LineThrough else null)
                    if (!done) Text(detail, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun AlertPreview() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExampleTag()
        listOf(
            "New breach found" to "You showed up in: ShopMart (you@example.com). Open Sift for your fix steps.",
            "Your monthly security report" to "No new breaches. Security score: 82. 2 tasks left.",
        ).forEach { (title, body) ->
            Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 3.dp, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Filled.Notifications, null, tint = MaterialTheme.colorScheme.primary)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Sift · now", style = MaterialTheme.typography.labelSmall)
                        Text(title, fontWeight = FontWeight.SemiBold)
                        Text(body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun PasswordPreview() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("••••••••••", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            ExampleTag()
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
            Text("  Leaked 3,861,493 times. Stop using this password everywhere.",
                color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold)
        }
        Text("Your password never leaves your phone. Only part of a scrambled version is sent to check it.",
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun BrokersPreview() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("People-search sites")
            Spacer(Modifier.weight(1f))
            ExampleTag()
        }
        listOf("Spokeo" to true, "Whitepages" to true, "TruePeopleSearch" to false, "FastPeopleSearch" to false).forEach { (name, done) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (done) Icons.Filled.CheckCircle else Icons.Filled.Warning, null,
                    tint = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Text("  $name", Modifier.weight(1f))
                Text(if (done) "Removed" else "Listed", style = MaterialTheme.typography.labelLarge)
            }
        }
        Text("Re-check reminder every 90 days, because these sites relist people.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ScorePreview() {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle("Security score")
            Spacer(Modifier.weight(1f))
            ExampleTag()
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            ScoreRing(41, "Day 1", MaterialTheme.colorScheme.error)
            Text("→", style = MaterialTheme.typography.headlineMedium)
            ScoreRing(86, "Week 4", MaterialTheme.colorScheme.primary)
        }
        Text("Every task you finish raises your score, so you can see your progress.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ScoreRing(value: Int, label: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { value / 100f }, modifier = Modifier.size(88.dp), strokeWidth = 8.dp,
                color = color, trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
            Text("$value", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

private val slides = listOf(
    Slide("See exactly where you're exposed", "Every breach your emails are in, and what was leaked: passwords, phone numbers, addresses.") { BreachesPreview() },
    Slide("A fix plan, not just bad news", "Sift turns each breach into simple steps, a few each week, with links straight to where you fix them.") { PlanPreview() },
    Slide("Alerts when it matters", "Sift checks your emails daily and tells you the moment you show up in a new breach.") { AlertPreview() },
    Slide("Check passwords privately", "Find out if a password has leaked without ever sending it anywhere.") { PasswordPreview() },
    Slide("Get off people-search sites", "Search yourself on data broker sites and follow guided opt-outs, with reminders when they relist you.") { BrokersPreview() },
    Slide("Watch your score climb", "Your security score shows how protected you are, and what to do next.") { ScorePreview() },
)

@Composable
fun DemoScreen(onStartTrial: () -> Unit, onClose: () -> Unit) {
    val pager = rememberPagerState { slides.size + 1 }
    val scope = rememberCoroutineScope()
    val last = slides.size

    Column(Modifier.fillMaxSize()) {
        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (page < slides.size) {
                    val s = slides[page]
                    Text(s.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(s.subtitle, style = MaterialTheme.typography.bodyLarge)
                    s.preview()
                } else {
                    Spacer(Modifier.size(24.dp))
                    Text("Try Sift Premium free for ${com.anthwil.sift.Features.TRIAL_DAYS} days", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text("Then \$2.99 a month or \$23.99 a year. Cancel any time in Google Play.",
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    SectionCard {
                        listOf(
                            "A step-by-step plan to fix every leak",
                            "Alerts if your email shows up in a new leak",
                            "Private password checks",
                            "Website hack checks",
                            "Phone and app update checks",
                            "Help removing your info from people-search sites",
                        ).forEach { Text("✓  $it") }
                    }
                    Button(onClick = onStartTrial, modifier = Modifier.fillMaxWidth()) { Text("Start ${com.anthwil.sift.Features.TRIAL_DAYS}-day free trial") }
                    Text("Your data stays on your phone. No accounts, no Sift servers.",
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        // Dots + navigation
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onClose) { Text(if (pager.currentPage == last) "Close" else "Skip") }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                repeat(slides.size + 1) { i ->
                    Box(
                        Modifier.padding(3.dp).size(if (i == pager.currentPage) 10.dp else 7.dp)
                            .background(
                                if (i == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                CircleShape,
                            )
                    )
                }
            }
            if (pager.currentPage < last) {
                TextButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) { Text("Next") }
            } else {
                Spacer(Modifier.size(64.dp))
            }
        }
    }
}
