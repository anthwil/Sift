package com.anthwil.sift.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.Features
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.Breach
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.DeviceCheck
import com.anthwil.sift.logic.FixTask
import com.anthwil.sift.net.PwnedPasswords
import com.anthwil.sift.net.XonApi
import com.anthwil.sift.net.normalizeDomain
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.anthwil.sift.logic.AppUpdates
import com.anthwil.sift.logic.AppStatus
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import java.text.NumberFormat

private val checkKinds = listOf("📧  Email", "🔑  Password", "🌐  Website", "📱  Phone")

/** The Check tab: every instant check in one place. */
@Composable
fun CheckScreen(onPremium: () -> Unit, onTour: () -> Unit, onPlan: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val requested by CheckNav.requested.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(requested) {
        requested?.let { selected = it; CheckNav.requested.value = null }
    }
    val state by SiftApp.instance.store.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            checkKinds.forEachIndexed { i, label ->
                val locked = !state.isPremium && i > 0
                FilterChip(
                    selected = selected == i,
                    onClick = { selected = i },
                    label = { Text(if (locked) "$label 🔒" else label, style = MaterialTheme.typography.labelLarge) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }
        Box(Modifier.weight(1f).padding(top = 8.dp)) {
            when (selected) {
                0 -> EmailsScreen(onPremium = onPremium, onTour = onTour, onPlan = onPlan)
                1 -> if (Features.PASSWORD_CHECK_PREMIUM && !state.isPremium) {
                    Column(Modifier.padding(16.dp)) {
                        PremiumLock("Check if your passwords have leaked, privately. Your password never leaves your phone.", onPremium, onTour)
                    }
                } else PasswordCheck()
                2 -> if (Features.SERVICE_CHECK_PREMIUM && !state.isPremium) {
                    Column(Modifier.padding(16.dp)) {
                        PremiumLock("Find out if a company you use has been hacked, and what to do about it.", onPremium, onTour)
                    }
                } else WebsiteCheck(onCheckEmail = { selected = 0 })
                else -> if (Features.DEVICE_CHECK_PREMIUM && !state.isPremium) {
                    Column(Modifier.padding(16.dp)) {
                        PremiumLock("Check that your phone and apps like Facebook, Instagram, TikTok and Gmail are up to date and set up safely.", onPremium, onTour)
                    }
                } else PhoneCheck()
            }
        }
    }
}

// ---------- Shared bits ----------

@Composable
private fun CheckIntro(icon: ImageVector, bg: Color, fg: Color, title: String, body: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, bg, fg)
        Column(Modifier.padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ResultBanner(good: Boolean, title: String, body: String) {
    val c = MaterialTheme.colorScheme
    val bg = if (good) c.primaryContainer else c.tertiaryContainer
    val fg = if (good) c.onPrimaryContainer else c.onTertiaryContainer
    Surface(color = bg, shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(if (good) Icons.Rounded.Celebration else Icons.Rounded.Warning, null,
                tint = if (good) c.primary else c.tertiary)
            Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = fg)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = fg)
            }
        }
    }
}

@Composable
private fun Steps(steps: List<FixTask>) {
    if (steps.isEmpty()) return
    Text("💡 Suggested next steps", style = MaterialTheme.typography.titleSmall)
    steps.forEachIndexed { i, t -> StepCard(i + 1, t, done = false, onToggle = {}, showDone = false) }
}

@Composable
private fun BusyButtonText(busy: Boolean, idle: String) {
    if (busy) {
        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        Text("  Checking…")
    } else Text(idle, fontWeight = FontWeight.Bold)
}

@Composable
private fun CheckPage(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

// ---------- Password ----------

@Composable
private fun PasswordCheck() {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val c = MaterialTheme.colorScheme
    var pw by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var timesSeen by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun run() {
        if (busy || pw.isEmpty()) return
        focus.clearFocus()
        val toCheck = pw
        busy = true; error = null
        scope.launch {
            try { timesSeen = PwnedPasswords.timesSeen(toCheck); pw = "" }
            catch (e: Exception) { error = e.message }
            finally { busy = false }
        }
    }

    CheckPage {
        SectionCard {
            CheckIntro(Icons.Rounded.Key, c.tertiaryContainer, c.tertiary, "Is your password safe?",
                "Type a password you use. We'll tell you if scammers already know it.")
            OutlinedTextField(
                value = pw, onValueChange = { pw = it; timesSeen = null },
                placeholder = { Text("Type a password") }, singleLine = true,
                shape = RoundedCornerShape(16.dp),
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { show = !show }) {
                        Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (show) "Hide" else "Show")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onAny = { run() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { run() }, enabled = !busy && pw.isNotEmpty(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                BusyButtonText(busy, "Check it")
            }
            Text("🔒 Private: your actual password is never sent anywhere or saved.",
                style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            error?.let { Text(it, color = c.error) }
        }

        timesSeen?.let { n ->
            if (n > 0) {
                ResultBanner(false, "Scammers know this password",
                    "It has shown up in leaks ${NumberFormat.getInstance().format(n)} times. Please stop using it, especially for email and banking.")
                Steps(listOf(
                    FixTask("pwcheck-change", "Change it everywhere you use it",
                        "Google can show you every account where you saved this password.",
                        0, 0, "https://passwords.google.com/checkup", "Check my passwords", 10,
                        listOf(
                            "Tap the button. Google checks the passwords your phone has saved.",
                            "Tap any account it flags and choose \"Change password\".",
                            "Start with your email and your bank.",
                        )),
                    FixTask("pwcheck-unique", "Let your phone make new passwords for you",
                        "Your phone can create a strong password for each account and remember it, so you don't have to.",
                        0, 0, "https://passwords.google.com", "Open my saved passwords", 3,
                        listOf(
                            "When a website asks you to make a password, tap \"Use suggested password\".",
                            "Your phone saves it and fills it in next time.",
                        )),
                ))
            } else {
                ResultBanner(true, "Good news! This password hasn't been leaked 🎉",
                    "Keep it safe by using it for just one account.")
            }
        }
    }
}

// ---------- Website ----------

@Composable
private fun WebsiteCheck(onCheckEmail: () -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val c = MaterialTheme.colorScheme
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<String, List<Breach>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun run() {
        val domain = normalizeDomain(input)
        if (busy || !domain.contains('.')) return
        focus.clearFocus()
        busy = true; error = null
        scope.launch {
            try { result = domain to XonApi.breachesForDomain(domain) }
            catch (e: Exception) { error = e.message }
            finally { busy = false }
        }
    }

    CheckPage {
        SectionCard {
            CheckIntro(Icons.Rounded.Language, c.secondaryContainer, c.secondary, "Has a company you use been hacked?",
                "Type a website, like netflix.com. Nothing about you is sent.")
            OutlinedTextField(
                value = input, onValueChange = { input = it; error = null },
                placeholder = { Text("netflix.com") }, singleLine = true,
                leadingIcon = { Icon(Icons.Rounded.Language, null) },
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onAny = { run() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { run() }, enabled = !busy && normalizeDomain(input).contains('.'),
                modifier = Modifier.fillMaxWidth().height(52.dp)) { BusyButtonText(busy, "Check it") }
            error?.let { Text(it, color = c.error) }
        }

        result?.let { (domain, list) ->
            if (list.isEmpty()) {
                ResultBanner(true, "Good news! $domain hasn't been hacked 🎉", "As far as we know, no customer data has leaked from them.")
            } else {
                ResultBanner(false, "$domain was hacked ${if (list.size == 1) "once" else "${list.size} times"}",
                    "If you have an account there, two quick steps will keep you safe.")
                SectionCard {
                    list.sortedByDescending { it.date }.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (b.date.isNotBlank()) "In ${b.date.take(4)}" else b.name, style = MaterialTheme.typography.titleSmall)
                                if (b.exposedData.isNotEmpty()) Text(
                                    "Leaked: " + b.exposedData.joinToString { it.lowercase() },
                                    style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                            }
                            if (b.records > 0) Text(compact(b.records), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        }
                    }
                }
                Steps(listOf(
                    FixTask("site-pw", "Change your $domain password",
                        "Your old password there may have leaked, so pick a new one.",
                        0, 0, "https://$domain", "Open $domain", 3,
                        listOf(
                            "Tap the button and sign in.",
                            "Find Settings or Account, then \"Change password\".",
                            "Pick a new password you don't use anywhere else.",
                        )),
                    FixTask("site-email", "See if your email was included",
                        "Check your own email to see exactly what leaked about you.", 0, 0, null),
                ))
                FilledTonalButton(onClick = onCheckEmail, modifier = Modifier.fillMaxWidth()) { Text("Check my email") }
            }
        }
    }
}

private fun compact(n: Long): String = when {
    n >= 1_000_000_000 -> "%.1fB accounts".format(n / 1e9)
    n >= 1_000_000 -> "%.1fM accounts".format(n / 1e6)
    n >= 1_000 -> "%.0fK accounts".format(n / 1e3)
    else -> "$n accounts"
}

// ---------- Phone ----------

@Composable
private fun PhoneCheck() {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var results by remember { mutableStateOf(DeviceCheck.run(ctx)) }
    var apps by remember { mutableStateOf(AppUpdates.check(ctx)) }
    // Re-check when the user comes back from Settings or the Play Store.
    LifecycleResumeEffect(Unit) {
        results = DeviceCheck.run(ctx); apps = AppUpdates.check(ctx)
        onPauseOrDispose { }
    }
    val passed = results.count { it.ok }

    CheckPage {
        SectionCard {
            CheckIntro(Icons.Rounded.PhoneAndroid, c.primaryContainer, c.primary, "Is this phone set up safely?",
                "We look at a few important settings. Nothing leaves your phone.")
            FilledTonalButton(onClick = { results = DeviceCheck.run(ctx) }, modifier = Modifier.fillMaxWidth()) { Text("Check again") }
        }
        if (passed == results.size) ResultBanner(true, "Your phone looks great 🎉", "Everything we checked is set up safely.")
        else ResultBanner(false, "${results.size - passed} ${if (results.size - passed == 1) "thing" else "things"} to fix",
            "Everything else looks good. Each fix only takes a few minutes.")

        results.sortedBy { it.ok }.forEach { r -> PhoneItem(r) }

        // ---- Automatic app updates ----
        Text("Your apps", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
        Text("Old versions of apps can have safety holes that updates have already fixed.",
            style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
        AutoUpdateCard(
            on = state.autoUpdatesOn,
            onSet = { v ->
                scope.launch {
                    store.update {
                        it.copy(
                            autoUpdatesOn = v,
                            completedTasks = if (v) it.completedTasks + "auto-updates" else it.completedTasks - "auto-updates",
                        )
                    }
                }
            },
        )

        // ---- Popular apps ----
        if (apps.isEmpty()) {
            Text("We didn't find Facebook, Instagram, TikTok or Gmail on this phone.",
                style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
        } else {
            val stale = apps.count { it.stale }
            Text(
                if (stale == 0) "Your popular apps are up to date 🎉" else "$stale ${if (stale == 1) "app needs" else "apps need"} an update",
                style = MaterialTheme.typography.titleMedium,
            )
            apps.sortedByDescending { it.stale }.forEach { a -> AppRow(a) }
        }
    }
}

@Composable
private fun PhoneItem(r: com.anthwil.sift.logic.DeviceResult) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var showHow by remember { mutableStateOf(false) }
    Surface(color = if (r.ok) c.surfaceContainerHighest else c.surfaceContainer, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    if (r.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                    if (r.ok) c.primaryContainer else c.tertiaryContainer,
                    if (r.ok) c.primary else c.tertiary, 40,
                )
                Text(r.title, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
            }
            Text(r.detail, style = MaterialTheme.typography.bodyLarge, color = if (r.ok) c.onSurfaceVariant else c.onSurface)
            if (!r.ok) {
                if (r.minutes > 0) Text("⏱  About ${r.minutes} ${if (r.minutes == 1) "minute" else "minutes"}", style = MaterialTheme.typography.labelLarge)
                if (r.howTo.isNotEmpty()) {
                    TextButton(onClick = { showHow = !showHow }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                        Text(if (showHow) "Hide steps" else "Show me how", style = MaterialTheme.typography.titleSmall)
                    }
                    if (showHow) r.howTo.forEachIndexed { i, line ->
                        Row { Text("${i + 1}.", Modifier.size(24.dp), style = MaterialTheme.typography.titleSmall); Text(line, style = MaterialTheme.typography.bodyLarge) }
                    }
                }
                Button(onClick = { openSettings(ctx, r.settingsAction) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text(r.buttonLabel, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun AutoUpdateCard(on: Boolean, onSet: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    var showHow by remember { mutableStateOf(false) }
    Surface(color = if (on) c.surfaceContainerHighest else c.surfaceContainer, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    if (on) Icons.Rounded.CheckCircle else Icons.Rounded.Autorenew,
                    if (on) c.primaryContainer else c.secondaryContainer,
                    if (on) c.primary else c.secondary, 40,
                )
                Text(
                    if (on) "Automatic updates are on" else "Turn on automatic updates",
                    Modifier.padding(start = 12.dp).weight(1f), style = MaterialTheme.typography.titleMedium,
                )
            }
            if (on) {
                Text("Your apps will update themselves. Nice!", style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant)
                TextButton(onClick = { onSet(false) }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("Undo") }
            } else {
                Text("Let the Play Store keep your apps up to date, so you never have to think about it.",
                    style = MaterialTheme.typography.bodyLarge)
                Text("⏱  About 2 minutes", style = MaterialTheme.typography.labelLarge)
                TextButton(onClick = { showHow = !showHow }, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(if (showHow) "Hide steps" else "Show me how", style = MaterialTheme.typography.titleSmall)
                }
                if (showHow) listOf(
                    "Tap \"Open Play Store\".",
                    "Tap your profile picture in the top-right corner.",
                    "Tap \"Settings\", then \"Network preferences\".",
                    "Tap \"Auto-update apps\" and choose \"Over any network\" or \"Over Wi-Fi only\".",
                    "Come back here and tap \"I did this\".",
                ).forEachIndexed { i, line ->
                    Row { Text("${i + 1}.", Modifier.size(24.dp), style = MaterialTheme.typography.titleSmall); Text(line, style = MaterialTheme.typography.bodyLarge) }
                }
                Button(onClick = { AppUpdates.openPlayStore(ctx) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Open Play Store", style = MaterialTheme.typography.titleSmall)
                }
                androidx.compose.material3.OutlinedButton(onClick = { onSet(true) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp)); Text("  I did this", style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
private fun AppRow(a: AppStatus) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    Surface(color = if (a.stale) c.surfaceContainer else c.surfaceContainerHighest, shape = RoundedCornerShape(20.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).background(if (a.stale) c.tertiaryContainer else c.primaryContainer, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { Text(a.emoji) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(a.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        AppUpdates.ageText(a.daysSinceUpdate) + if (a.stale) "" else " ✓",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (a.stale) c.tertiary else c.onSurfaceVariant,
                    )
                }
                if (!a.stale) TextButton(onClick = { AppUpdates.openInPlayStore(ctx, a.packageName) }) { Text("Check") }
            }
            if (a.stale) Button(onClick = { AppUpdates.openInPlayStore(ctx, a.packageName) }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("Update ${a.name}", style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}
