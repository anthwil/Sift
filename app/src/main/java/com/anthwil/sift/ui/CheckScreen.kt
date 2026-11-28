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
import kotlinx.coroutines.launch
import java.text.NumberFormat

private val checkKinds = listOf("📧  Email", "🔑  Password", "🌐  Website", "📱  Phone")

/** The Check tab: every instant check in one place. */
@Composable
fun CheckScreen(onPremium: () -> Unit, onTour: () -> Unit, onPlan: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val state by SiftApp.instance.store.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            checkKinds.forEachIndexed { i, label ->
                FilterChip(
                    selected = selected == i,
                    onClick = { selected = i },
                    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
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
                2 -> WebsiteCheck(onCheckEmail = { selected = 0 })
                else -> PhoneCheck()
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
            CheckIntro(Icons.Rounded.Key, c.tertiaryContainer, c.tertiary, "Has this password leaked?",
                "Find out privately. Your password never leaves your phone.")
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
                BusyButtonText(busy, "Check password")
            }
            Text("🔒 Only the first 5 characters of a scrambled version are sent to Have I Been Pwned. Nothing is saved.",
                style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            error?.let { Text(it, color = c.error) }
        }

        timesSeen?.let { n ->
            if (n > 0) {
                ResultBanner(false, "This password has leaked",
                    "It showed up ${NumberFormat.getInstance().format(n)} times in known breaches. That's very common, but it means attackers try it first.")
                Steps(listOf(
                    FixTask("pwcheck-change", "Stop using this password", "Change it on every account where you use it. Google Password Checkup shows you where.",
                        0, 0, "https://passwords.google.com/checkup", "Run Password Checkup"),
                    FixTask("pwcheck-unique", "Give each account its own password",
                        "Let Google Password Manager create and remember strong, unique passwords for you.",
                        0, 0, "https://passwords.google.com", "Open Password Manager"),
                ))
            } else {
                ResultBanner(true, "Not found in any leaks 🎉",
                    "Nice! Keep it strong by using it on just one account.")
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
            CheckIntro(Icons.Rounded.Language, c.secondaryContainer, c.secondary, "Has a website been breached?",
                "Check any company you have an account with. No personal info is sent.")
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
                modifier = Modifier.fillMaxWidth().height(52.dp)) { BusyButtonText(busy, "Check website") }
            error?.let { Text(it, color = c.error) }
        }

        result?.let { (domain, list) ->
            if (list.isEmpty()) {
                ResultBanner(true, "No known breaches for $domain 🎉", "Good news. Still use a unique password there.")
            } else {
                ResultBanner(false, "$domain has had ${list.size} ${if (list.size == 1) "breach" else "breaches"}",
                    "If you have an account there, a couple of quick steps will keep you safe.")
                SectionCard {
                    list.sortedByDescending { it.date }.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.name + (if (b.date.isNotBlank()) " · ${b.date.take(4)}" else ""), style = MaterialTheme.typography.titleSmall)
                                if (b.exposedData.isNotEmpty()) Text(b.exposedData.joinToString(),
                                    style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                            }
                            if (b.records > 0) Text(compact(b.records), style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        }
                    }
                }
                Steps(listOf(
                    FixTask("site-pw", "Change your $domain password", "Pick a new password you don't use anywhere else.",
                        0, 0, "https://$domain", "Go to $domain"),
                    FixTask("site-email", "Check if your email was included", "See which breaches your own email is in.",
                        0, 0, null),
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
    var results by remember { mutableStateOf(DeviceCheck.run(ctx)) }
    val passed = results.count { it.ok }

    CheckPage {
        SectionCard {
            CheckIntro(Icons.Rounded.PhoneAndroid, c.primaryContainer, c.primary, "Is this phone locked down?",
                "A quick look at the settings that matter most. Runs entirely on your phone.")
            FilledTonalButton(onClick = { results = DeviceCheck.run(ctx) }, modifier = Modifier.fillMaxWidth()) { Text("Check again") }
        }
        if (passed == results.size) ResultBanner(true, "All ${results.size} checks passed 🎉", "Your phone settings look great.")
        else ResultBanner(false, "$passed of ${results.size} checks passed",
            "Just ${results.size - passed} ${if (results.size - passed == 1) "setting" else "settings"} to fix. Each takes about a minute.")

        results.sortedBy { it.ok }.forEach { r ->
            Surface(color = c.surfaceContainerHighest, shape = RoundedCornerShape(20.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.Top) {
                    IconBadge(
                        if (r.ok) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                        if (r.ok) c.primaryContainer else c.tertiaryContainer,
                        if (r.ok) c.primary else c.tertiary, 36,
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(r.title, style = MaterialTheme.typography.titleSmall)
                        Text(r.detail, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                        if (!r.ok) FilledTonalButton(onClick = { openSettings(ctx, r.settingsAction) }) { Text("Fix it") }
                    }
                }
            }
        }
    }
}
