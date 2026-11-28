package com.anthwil.sift.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.core.content.ContextCompat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.Features
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.Breach
import com.anthwil.sift.data.MonitoredEmail
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.FixPlan
import com.anthwil.sift.logic.FixTask
import com.anthwil.sift.data.EmailChecker
import com.anthwil.sift.net.isValidEmail
import kotlinx.coroutines.launch
import java.time.Year

// ---------- Friendly labels and risk ----------

private data class DataKind(val icon: ImageVector, val label: String, val sensitive: Boolean, val why: String = "")

private fun kindOf(raw: String): DataKind {
    val r = raw.lowercase()
    return when {
        "password" in r -> DataKind(Icons.Rounded.Key, "Password", true, "Someone could try it to sign in as you.")
        "security question" in r -> DataKind(Icons.Rounded.Lock, "Security answers", true, "Like \"your first pet's name\". Used to reset passwords.")
        "credit card" in r || "bank" in r || "payment" in r -> DataKind(Icons.Rounded.CreditCard, "Card or bank details", true, "Check your statements for charges you didn't make.")
        "birth" in r -> DataKind(Icons.Rounded.Cake, "Birthday", true, "Can help someone pretend to be you.")
        "social security" in r || "government" in r || "passport" in r -> DataKind(Icons.Rounded.Shield, "ID numbers", true, "Can be used to open accounts in your name.")
        "phone" in r -> DataKind(Icons.Rounded.Phone, "Phone number", true, "You may get more scam calls and texts.")
        "physical address" in r || "home address" in r -> DataKind(Icons.Rounded.Home, "Home address", true, "Shows where you live.")
        "email" in r -> DataKind(Icons.Rounded.Email, "email", false)
        "username" in r -> DataKind(Icons.Rounded.AlternateEmail, "username", false)
        "name" in r -> DataKind(Icons.Rounded.Person, "name", false)
        "ip address" in r -> DataKind(Icons.Rounded.Public, "internet location", false)
        else -> DataKind(Icons.Rounded.Info, raw.lowercase(), false)
    }
}

private enum class Risk(val label: String) { Low("Low risk"), Medium("Medium risk"), High("Worth fixing soon") }

private fun riskOf(breaches: List<Breach>): Risk {
    val kinds = breaches.flatMap { it.exposedData }.map(::kindOf)
    return when {
        kinds.any { it.sensitive } -> Risk.High
        kinds.any { it.label == "Phone number" || it.label == "Home address" } -> Risk.Medium
        else -> Risk.Low
    }
}

private fun plural(n: Int, one: String, many: String = one + "s") = if (n == 1) "1 $one" else "$n $many"

private fun ago(ms: Long): String {
    if (ms == 0L) return ""
    val mins = (System.currentTimeMillis() - ms) / 60_000
    return when {
        mins < 2 -> "Checked just now"
        mins < 60 -> "Checked $mins min ago"
        mins < 60 * 24 -> "Checked ${mins / 60} hr ago"
        else -> "Checked ${mins / (60 * 24)} days ago"
    }
}

// ---------- Screen ----------

@Composable
fun EmailsScreen(onPremium: () -> Unit, onTour: () -> Unit, onPlan: () -> Unit = {}) {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val snackbar = LocalSnackbar.current
    val ctx = LocalContext.current
    var notifGranted by remember { mutableStateOf(notificationsAllowed(ctx)) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notifGranted = granted
        scope.launch { store.update { it.copy(askedNotificationPermission = true) } }
    }
    val showAlertPrompt = state.isPremium && state.emails.isNotEmpty() && !notifGranted && !state.askedNotificationPermission

    fun remove(email: MonitoredEmail) {
        val index = state.emails.indexOfFirst { it.address == email.address }
        scope.launch {
            store.update { s -> s.copy(emails = s.emails.filter { it.address != email.address }) }
            val res = snackbar.showSnackbar("Removed ${email.address}", actionLabel = "Undo", duration = SnackbarDuration.Short)
            if (res == SnackbarResult.ActionPerformed) {
                store.update { s ->
                    if (s.emails.any { it.address == email.address }) s
                    else s.copy(emails = s.emails.toMutableList().apply { add(index.coerceIn(0, size), email) })
                }
            }
        }
    }

    val canAdd = state.isPremium || state.emails.size < Features.FREE_EMAIL_LIMIT

    fun check(address: String) {
        val email = address.trim().lowercase()
        if (busy != null || !isValidEmail(email)) return
        focus.clearFocus()
        busy = email; error = null
        scope.launch {
            try {
                EmailChecker.check(store, email)
                input = ""
            } catch (e: Exception) {
                error = e.message ?: "Something went wrong."
            } finally {
                busy = null
            }
        }
    }

    fun toggleTask(id: String) = scope.launch {
        store.update { s -> s.copy(completedTasks = if (id in s.completedTasks) s.completedTasks - id else s.completedTasks + id) }
    }

    LazyColumn(
        Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(Icons.Rounded.Shield, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Is your email out there?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("We'll check known data breaches and tell you exactly what to do.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (canAdd) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; error = null },
                        placeholder = { Text("you@example.com") },
                        leadingIcon = { Icon(Icons.Rounded.Email, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onAny = { check(input) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { check(input) },
                        enabled = busy == null && isValidEmail(input),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        if (busy != null) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Text("  Checking…")
                        } else Text("Check my email", fontWeight = FontWeight.SemiBold)
                    }
                    Text("🔒 Your email goes straight from your phone to XposedOrNot.com. Sift never stores it on a server.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("Free accounts can check ${Features.FREE_EMAIL_LIMIT} email. Premium covers all of them.",
                        style = MaterialTheme.typography.bodyMedium)
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        if (showAlertPrompt) item {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("  Want a heads-up?", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    Text("Sift can alert you if your email shows up in a new breach, so you can act fast.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }) { Text("Turn on alerts") }
                        TextButton(onClick = { scope.launch { store.update { it.copy(askedNotificationPermission = true) } } }) { Text("Not now") }
                    }
                }
            }
        }
        if (!canAdd) item { PremiumLock("Monitor all your email addresses and get alerts when they show up in new breaches.", onPremium, onTour) }

        items(state.emails, key = { it.address }) { email ->
            EmailResultCard(
                email = email,
                premium = state.isPremium,
                completed = state.completedTasks,
                refreshing = busy == email.address,
                onRefresh = { check(email.address) },
                onRemove = { remove(email) },
                onToggleTask = { toggleTask(it) },
                onPremium = onPremium,
                onTour = onTour,
                onPlan = onPlan,
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

// ---------- Pieces ----------

@Composable
private fun IconBubble(icon: ImageVector, bg: Color, fg: Color, size: Int = 44) {
    Box(Modifier.size(size.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = fg, modifier = Modifier.size((size * 0.5).dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmailResultCard(
    email: MonitoredEmail,
    premium: Boolean,
    completed: Set<String>,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onRemove: () -> Unit,
    onToggleTask: (String) -> Unit,
    onPremium: () -> Unit,
    onTour: () -> Unit,
    onPlan: () -> Unit,
) {
    val n = email.breaches.size
    val colors = MaterialTheme.colorScheme

    SectionCard(Modifier.animateContentSize()) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(colors.secondaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Text(email.address.first().uppercase(), color = colors.onSecondaryContainer, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(email.address, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(ago(email.lastChecked), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (refreshing) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            else IconButton(onClick = onRefresh) { Icon(Icons.Rounded.Refresh, "Check again", tint = colors.onSurfaceVariant) }
            IconButton(onClick = onRemove) { Icon(Icons.Rounded.Delete, "Remove", tint = colors.onSurfaceVariant) }
        }

        if (n == 0) {
            Surface(color = colors.primaryContainer, shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Celebration, null, tint = colors.primary)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("Good news: no known breaches!", fontWeight = FontWeight.SemiBold, color = colors.onPrimaryContainer)
                        Text("Keep it that way with strong, unique passwords and 2-step login.",
                            style = MaterialTheme.typography.bodySmall, color = colors.onPrimaryContainer)
                    }
                }
            }
        }

        if (n > 0) {
        // Calm summary
        val oldCount = email.breaches.count { (it.date.take(4).toIntOrNull() ?: 9999) <= Year.now().value - 5 }
        Surface(color = colors.secondaryContainer, shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Your email was in ${plural(n, "data leak")}", style = MaterialTheme.typography.titleLarge,
                    color = colors.onSecondaryContainer)
                Text(
                    when {
                        oldCount == n -> "They're all from years ago. A few quick fixes will protect you."
                        oldCount > 0 -> "Most are from years ago. A few quick fixes will protect you."
                        else -> "This happens to most people. A few quick fixes will protect you."
                    },
                    style = MaterialTheme.typography.bodyLarge, color = colors.onSecondaryContainer,
                )
            }
        }

        // What was leaked, in plain words
        val kinds = email.breaches.flatMap { it.exposedData }.map(::kindOf).distinctBy { it.label }
        val important = kinds.filter { it.sensitive }
        val minor = kinds.filterNot { it.sensitive }
        if (important.isNotEmpty()) {
            Text("What needs your attention", style = MaterialTheme.typography.titleMedium)
            important.forEach { k ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBubble(k.icon, colors.tertiaryContainer, colors.tertiary, 40)
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(k.label, style = MaterialTheme.typography.titleSmall)
                        Text(k.why, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                }
            }
        }
        if (minor.isNotEmpty()) {
            val list = minor.map { it.label }.let { l -> if (l.size == 1) l[0] else l.dropLast(1).joinToString(", ") + " and " + l.last() }
            Text("Also included: your $list. These are common and low risk.",
                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
        }

        // One step at a time
        val suggestions = FixPlan.suggestedFor(email, completed)
        if (suggestions.isNotEmpty()) {
            if (!premium) {
                Surface(color = colors.primaryContainer, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your step-by-step fix plan is ready", style = MaterialTheme.typography.titleMedium, color = colors.onPrimaryContainer)
                        Text(
                            "Sift has ${plural(FixPlan.tasksFor(email).size + 1, "simple step")} to protect you from these leaks, " +
                                "with easy instructions for each one. It'll also let you know if your email shows up in a new leak.",
                            style = MaterialTheme.typography.bodyLarge, color = colors.onPrimaryContainer,
                        )
                        Button(onClick = onPremium, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Try free for ${com.anthwil.sift.Features.TRIAL_DAYS} days") }
                        TextButton(onClick = onTour, modifier = Modifier.fillMaxWidth()) { Text("See what's included") }
                    }
                }
            } else {
            Text("Your next step", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
            StepCard(1, suggestions.first(), done = false, onToggle = onToggleTask, featured = true)
            val rest = suggestions.drop(1)
            if (rest.isNotEmpty()) {
                if (premium) {
                    Text("Coming up after that", style = MaterialTheme.typography.titleSmall, color = colors.onSurfaceVariant)
                    rest.forEachIndexed { i, t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(26.dp).background(colors.surfaceContainer, CircleShape), contentAlignment = Alignment.Center) {
                                Text("${i + 2}", style = MaterialTheme.typography.labelLarge, color = colors.primary)
                            }
                            Text(t.title, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    OutlinedButton(onClick = onPlan, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("See all my steps")
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.padding(start = 6.dp).size(18.dp))
                    }
                } else {
                    Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${plural(rest.size, "more step")} ready for you", style = MaterialTheme.typography.titleSmall)
                            Text("Premium walks you through every step and lets you know if your email shows up in a new leak.",
                                style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                            Button(onClick = onPremium, modifier = Modifier.fillMaxWidth()) { Text("Try free for ${com.anthwil.sift.Features.TRIAL_DAYS} days") }
                            TextButton(onClick = onTour, modifier = Modifier.fillMaxWidth()) { Text("See what's included") }
                        }
                    }
                }
            }
        }
        }

        // Breach list (collapsed by default)
        if (premium) {
            var open by remember { mutableStateOf(false) }
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Which websites leaked it (${n})", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
            }
            AnimatedVisibility(open) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    email.breaches.sortedByDescending { it.date }.forEach { BreachRow(it) }
                }
            }
        }
        }
    }
}

@Composable
private fun BreachRow(b: Breach) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val year = b.date.take(4).toIntOrNull()
    val old = year != null && Year.now().value - year >= 5

    Column(Modifier.fillMaxWidth().clickable { expanded = !expanded }, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(32.dp).background(colors.surfaceContainer, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Text(b.name.first().uppercase(), fontWeight = FontWeight.Bold, color = colors.primary)
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(b.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (year != null) Text("$year", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    if (old) {
                        Surface(color = colors.surfaceContainer, shape = RoundedCornerShape(50), modifier = Modifier.padding(start = 6.dp)) {
                            Text("Old", Modifier.padding(horizontal = 8.dp, vertical = 1.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            Row {
                b.exposedData.map(::kindOf).distinctBy { it.label }.take(5).forEach {
                    Icon(it.icon, it.label, Modifier.padding(start = 4.dp).size(16.dp),
                        tint = if (it.sensitive) colors.tertiary else colors.onSurfaceVariant)
                }
            }
        }
        AnimatedVisibility(expanded) {
            Column(Modifier.padding(start = 42.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(b.exposedData.joinToString { kindOf(it).label }, style = MaterialTheme.typography.bodySmall)
                if (b.description.isNotBlank()) Text(b.description.take(400),
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
        }
    }
}

/** Android 12 and below grant notifications automatically. */
fun notificationsAllowed(ctx: android.content.Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
