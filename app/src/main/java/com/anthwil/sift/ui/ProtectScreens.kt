package com.anthwil.sift.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.Features
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.AccountEntry
import com.anthwil.sift.logic.Broker
import com.anthwil.sift.logic.Brokers
import com.anthwil.sift.logic.KnownAccounts
import com.anthwil.sift.logic.Score
import kotlinx.coroutines.launch
import java.util.UUID

private const val DAY_MS = 24L * 60 * 60 * 1000

@Composable
private fun ProgressHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, done: Int, total: Int, label: String) {
    val c = MaterialTheme.colorScheme
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, c.secondaryContainer, c.secondary, 48)
            Column(Modifier.padding(start = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
            }
        }
        if (total > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (done == total) "All done! 🎉" else "$done of $total $label",
                    style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
                )
            }
            LinearProgressIndicator(
                progress = { done.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                trackColor = c.surfaceContainer, strokeCap = StrokeCap.Round,
            )
        }
    }
}

// ---------------- People-search sites ----------------

@Composable
fun BrokersScreen() {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(state.fullName) }
    var city by remember { mutableStateOf(state.city) }
    var st by remember { mutableStateOf(state.stateCode) }
    var mail by remember { mutableStateOf(state.contactEmail.ifBlank { state.emails.firstOrNull()?.address.orEmpty() }) }
    val saved = state.fullName.isNotBlank() && state.city.isNotBlank() && state.stateCode.length == 2
    var editing by remember { mutableStateOf(!saved) }
    val doneCount = Brokers.all.count { !Score.brokerDue(state, it.id) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProgressHeader(
            Icons.Rounded.PersonSearch, "Shrink your public footprint",
            "People-search sites publish addresses, phone numbers and relatives. Removing yourself is free. Each site takes about 5–10 minutes.",
            doneCount, Brokers.all.size, "sites done",
        )

        // Who to search for
        SectionCard {
            if (editing) {
                Text("Who should we look for?", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true,
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                    OutlinedTextField(st, { st = it.take(2).uppercase() }, label = { Text("State") }, singleLine = true,
                        placeholder = { Text("AZ") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(0.45f))
                }
                OutlinedTextField(mail, { mail = it }, label = { Text("Your email (for confirmation links)") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth())
                Button(
                    enabled = name.isNotBlank() && city.isNotBlank() && st.length == 2,
                    onClick = {
                        scope.launch { store.update { it.copy(fullName = name.trim(), city = city.trim(), stateCode = st.trim(), contactEmail = mail.trim()) } }
                        editing = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Save") }
                Text("🔒 Saved on this phone only. Searches open in your own browser.",
                    style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Searching for", style = MaterialTheme.typography.labelMedium, color = c.onSurfaceVariant)
                        Text("${state.fullName} · ${state.city}, ${state.stateCode}", style = MaterialTheme.typography.titleSmall)
                    }
                    IconButton(onClick = { editing = true }) { Icon(Icons.Rounded.Edit, "Edit") }
                }
            }
        }

        Surface(color = c.secondaryContainer, shape = RoundedCornerShape(16.dp)) {
            Text(
                "💡 Tip: some sites email a confirmation link. Check your spam folder if you don't see it.",
                Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium, color = c.onSecondaryContainer,
            )
        }

        Brokers.all.forEach { b ->
            BrokerCard(
                b, saved,
                listing = state.brokerListing[b.id],
                emailBody = { Brokers.emailBody(b, state.fullName, state.city, state.stateCode, state.brokerListing[b.id]) },
                doneAt = state.brokerDoneAt[b.id],
                due = Score.brokerDue(state, b.id),
                onDone = { scope.launch { store.update { it.copy(brokerDoneAt = it.brokerDoneAt + (b.id to System.currentTimeMillis())) } } },
                onUndo = { scope.launch { store.update { it.copy(brokerDoneAt = it.brokerDoneAt - b.id) } } },
                search = { b.searchUrl(state.fullName, state.city, state.stateCode) },
            )
        }
    }
}

@Composable
private fun BrokerCard(
    b: Broker, ready: Boolean, listing: String?, emailBody: () -> String, doneAt: Long?, due: Boolean,
    onDone: () -> Unit, onUndo: () -> Unit, search: () -> String,
) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val openRoute = LocalOpenRoute.current
    val removed = doneAt != null && !due
    val recheck = doneAt != null && due
    var open by remember { mutableStateOf(false) }

    SectionCard(Modifier.animateContentSize()) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(if (removed) c.primaryContainer else c.surfaceContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (removed) Icon(Icons.Rounded.Check, null, tint = c.primary)
                else Text(b.name.first().toString(), fontWeight = FontWeight.Bold, color = c.primary)
            }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(b.name, style = MaterialTheme.typography.titleSmall)
                Text(b.effort, style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            StatusPill(
                when { removed -> "Removed"; recheck -> "Re-check"; else -> "To do" },
                when { removed -> c.primaryContainer; recheck -> c.tertiaryContainer; else -> c.surfaceContainer },
                when { removed -> c.onPrimaryContainer; recheck -> c.onTertiaryContainer; else -> c.onSurfaceVariant },
            )
            Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, Modifier.padding(start = 4.dp))
        }

        if (removed && !open) {
            val left = ((doneAt!! + Features.BROKER_RECHECK_DAYS * DAY_MS - System.currentTimeMillis()) / DAY_MS).coerceAtLeast(0)
            Text("Nice! Sift will remind you to re-check in $left days, since these sites sometimes relist people.",
                style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }
        if (recheck && !open) {
            Text("It's been ${Features.BROKER_RECHECK_DAYS} days. Search again to make sure you haven't been relisted.",
                style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
        }

        AnimatedVisibility(open) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = c.outlineVariant)
                b.steps.forEachIndexed { i, step ->
                    Row(verticalAlignment = Alignment.Top) {
                        Box(Modifier.size(24.dp).background(c.primary, CircleShape), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", color = c.onPrimary, style = MaterialTheme.typography.labelMedium)
                        }
                        Text(step, Modifier.padding(start = 10.dp).weight(1f), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Button(
                    enabled = ready,
                    onClick = { OptOutNav.brokerId.value = b.id; openRoute("optout") },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) { Text("Remove me from ${b.name}", style = MaterialTheme.typography.titleSmall) }
                Text(
                    if (b.needsListing) "Sift opens ${b.name}, you tap \"This is me\", and we fill in the form for you."
                    else "Sift opens the form and fills it in for you.",
                    style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant,
                )
                if (b.optOutEmail != null) OutlinedButton(
                    enabled = ready,
                    onClick = { sendRemovalEmail(ctx, b.optOutEmail, Brokers.emailSubject(b), emailBody()) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) { Text("Or send a removal email instead") }
                if (!listing.isNullOrBlank()) Text("✓ We saved your listing link.", style = MaterialTheme.typography.bodySmall, color = c.primary)
                TextButton(onClick = { openUrl(ctx, search()) }, enabled = ready) { Text("Search ${b.name} in my browser") }
                if (!ready) Text("Add your name and city above first.", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
                if (removed) TextButton(onClick = onUndo) { Text("Mark as not done") }
                else Button(onClick = { onDone(); open = false }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Check, null, Modifier.size(18.dp)); Text("  I've removed myself")
                }
            }
        }
    }
}

@Composable
private fun StatusPill(text: String, bg: androidx.compose.ui.graphics.Color, fg: androidx.compose.ui.graphics.Color) {
    Surface(color = bg, shape = RoundedCornerShape(50)) {
        Text(text, Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelMedium, color = fg)
    }
}

// ---------------- Key accounts ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountsScreen() {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    var custom by remember { mutableStateOf("") }
    val protected = state.accounts.count { it.has2fa && it.uniquePassword }
    val suggestions = KnownAccounts.all.filter { k -> state.accounts.none { it.kind == k.id } }

    fun add(entry: AccountEntry) = scope.launch { store.update { it.copy(accounts = it.accounts + entry) } }
    fun edit(id: String, f: (AccountEntry) -> AccountEntry) = scope.launch {
        store.update { s -> s.copy(accounts = s.accounts.map { if (it.id == id) f(it) else it }) }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ProgressHeader(
            Icons.Rounded.ManageAccounts, "Lock down your key accounts",
            "An account is protected when it has 2-step login and its own password. Sift never asks for your passwords.",
            protected, state.accounts.size, "accounts protected",
        )

        if (suggestions.isNotEmpty()) SectionCard {
            Text(if (state.accounts.isEmpty()) "Which of these do you use?" else "Add more", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                suggestions.forEach { k ->
                    AssistChip(
                        onClick = { add(AccountEntry(UUID.randomUUID().toString(), k.name, kind = k.id)) },
                        label = { Text("${k.emoji}  ${k.name}") },
                        leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(50),
                        colors = AssistChipDefaults.assistChipColors(containerColor = c.surfaceContainer),
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(custom, { custom = it }, placeholder = { Text("Something else?") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f))
                FilledTonalButton(enabled = custom.isNotBlank(), onClick = {
                    add(AccountEntry(UUID.randomUUID().toString(), custom.trim())); custom = ""
                }) { Text("Add") }
            }
        }

        state.accounts.sortedBy { it.has2fa && it.uniquePassword }.forEach { a ->
            AccountCard(
                a,
                onToggle2fa = { v -> edit(a.id) { it.copy(has2fa = v) } },
                onToggleUnique = { v -> edit(a.id) { it.copy(uniquePassword = v) } },
                onRemove = { scope.launch { store.update { s -> s.copy(accounts = s.accounts.filter { it.id != a.id }) } } },
            )
        }
    }
}

@Composable
private fun AccountCard(a: AccountEntry, onToggle2fa: (Boolean) -> Unit, onToggleUnique: (Boolean) -> Unit, onRemove: () -> Unit) {
    val ctx = LocalContext.current
    val c = MaterialTheme.colorScheme
    val known = KnownAccounts.byId(a.kind)
    val ok = a.has2fa && a.uniquePassword

    SectionCard(Modifier.animateContentSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(if (ok) c.primaryContainer else c.surfaceContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(known?.emoji ?: a.name.first().uppercase(), fontWeight = FontWeight.Bold, color = c.primary) }
            Text(a.name, Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleSmall)
            StatusPill(
                if (ok) "Protected" else "Needs work",
                if (ok) c.primaryContainer else c.tertiaryContainer,
                if (ok) c.onPrimaryContainer else c.onTertiaryContainer,
            )
            IconButton(onClick = onRemove) { Icon(Icons.Rounded.Delete, "Remove", tint = c.onSurfaceVariant) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("2-step login is on", style = MaterialTheme.typography.bodyLarge)
                Text("A code or prompt when you sign in", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Switch(a.has2fa, onToggle2fa)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Uses its own password", style = MaterialTheme.typography.bodyLarge)
                Text("Not reused on any other site", style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant)
            }
            Switch(a.uniquePassword, onToggleUnique)
        }
        if (!a.has2fa) FilledTonalButton(
            onClick = { openUrl(ctx, KnownAccounts.setupUrl(a.kind, a.name)) }, modifier = Modifier.fillMaxWidth(),
        ) { Text("Turn on 2-step for ${a.name}") }
        else if (!a.uniquePassword) FilledTonalButton(
            onClick = { openUrl(ctx, "https://passwords.google.com/checkup") }, modifier = Modifier.fillMaxWidth(),
        ) { Text("Check for reused passwords") }
    }
}

/** Opens the user's own email app with the removal request ready to send. */
private fun sendRemovalEmail(ctx: android.content.Context, to: String, subject: String, body: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:"))
        .putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf(to))
        .putExtra(android.content.Intent.EXTRA_SUBJECT, subject)
        .putExtra(android.content.Intent.EXTRA_TEXT, body)
        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    try { ctx.startActivity(intent) } catch (_: Exception) {
        openUrl(ctx, "mailto:$to?subject=" + android.net.Uri.encode(subject) + "&body=" + android.net.Uri.encode(body))
    }
}
