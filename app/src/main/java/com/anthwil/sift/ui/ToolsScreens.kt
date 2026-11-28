package com.anthwil.sift.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.Features
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.AccountEntry
import com.anthwil.sift.data.Breach
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.logic.Brokers
import com.anthwil.sift.logic.DeviceCheck
import com.anthwil.sift.logic.Score
import com.anthwil.sift.net.PwnedPasswords
import com.anthwil.sift.net.XonApi
import com.anthwil.sift.net.normalizeDomain
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Storefront
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.UUID

private data class Tool(val route: String, val title: String, val blurb: String, val premium: Boolean)

private val tools = listOf(
    Tool("device", "Phone security checkup", "Screen lock, updates, and risky settings", Features.DEVICE_CHECK_PREMIUM),
    Tool("services", "Has a service been breached?", "Check any company you use, like netflix.com", Features.SERVICE_CHECK_PREMIUM),
    Tool("password", "Password check", "See if a password has leaked, without sending it", Features.PASSWORD_CHECK_PREMIUM),
    Tool("brokers", "Data brokers", "Find and remove yourself from people-search sites", Features.BROKERS_PREMIUM),
    Tool("accounts", "Account inventory", "Track 2FA and unique passwords on key accounts", Features.ACCOUNTS_PREMIUM),
)

@Composable
fun ToolsScreen(onOpen: (String) -> Unit) {
    val state by SiftApp.instance.store.state.collectAsStateWithLifecycle()
    val c = MaterialTheme.colorScheme
    val style = mapOf(
        "device" to Triple(Icons.Rounded.PhoneAndroid, c.primaryContainer, c.primary),
        "services" to Triple(Icons.Rounded.Storefront, c.secondaryContainer, c.secondary),
        "password" to Triple(Icons.Rounded.Key, c.tertiaryContainer, c.tertiary),
        "brokers" to Triple(Icons.Rounded.PersonSearch, c.secondaryContainer, c.secondary),
        "accounts" to Triple(Icons.Rounded.ManageAccounts, c.primaryContainer, c.primary),
    )
    LazyColumn(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Handy tools to protect yourself, one tap away.",
                style = MaterialTheme.typography.bodyLarge, color = c.onSurfaceVariant, modifier = Modifier.padding(4.dp))
        }
        items(tools, key = { it.route }) { t ->
            val locked = t.premium && !state.isPremium
            val (icon, bg, fg) = style.getValue(t.route)
            SectionCard(Modifier.clickable { onOpen(if (locked) "premium" else t.route) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon, bg, fg, 48)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(t.title, style = MaterialTheme.typography.titleMedium)
                        Text(t.blurb, style = MaterialTheme.typography.bodyMedium, color = c.onSurfaceVariant)
                    }
                    if (locked) Icon(Icons.Rounded.Lock, "Premium", tint = c.onSurfaceVariant)
                    else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = c.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
internal fun ScrollPage(content: @Composable () -> Unit) {
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
fun DeviceScreen() {
    val ctx = LocalContext.current
    var results by remember { mutableStateOf(DeviceCheck.run(ctx)) }
    ScrollPage {
        Text("${results.count { it.ok }} of ${results.size} checks passed", style = MaterialTheme.typography.titleMedium)
        results.forEach { r ->
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (r.ok) Icons.Filled.CheckCircle else Icons.Filled.Warning, null,
                        tint = if (r.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    Text(r.title, Modifier.padding(start = 8.dp), fontWeight = FontWeight.SemiBold)
                }
                Text(r.detail, style = MaterialTheme.typography.bodyMedium)
                if (!r.ok) OutlinedButton(onClick = { openSettings(ctx, r.settingsAction) }) { Text("Open settings") }
            }
        }
        Button(onClick = { results = DeviceCheck.run(ctx) }) { Text("Check again") }
    }
}

@Composable
fun ServicesScreen() {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Pair<String, List<Breach>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current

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

    ScrollPage {
        Text("Enter a company's website to see if it has had a known breach. No personal info is sent.")
        OutlinedTextField(
            value = input, onValueChange = { input = it; error = null },
            label = { Text("Website, e.g. netflix.com") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onAny = { run() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            enabled = !busy && normalizeDomain(input).contains('.'),
            onClick = { run() },
        ) { Text(if (busy) "Checking…" else "Check") }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        result?.let { (domain, list) ->
            if (list.isEmpty()) {
                Text("No known breaches for $domain.", style = MaterialTheme.typography.titleMedium)
            } else {
                Text("$domain: ${list.size} known breach(es)", style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error)
                list.forEach { b ->
                    SectionCard {
                        Text(b.name + (if (b.date.isNotBlank()) " (${b.date})" else ""), fontWeight = FontWeight.SemiBold)
                        if (b.records > 0) Text("${NumberFormat.getInstance().format(b.records)} accounts")
                        if (b.exposedData.isNotEmpty()) Text("Exposed: " + b.exposedData.joinToString(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text("If you have an account there, change that password and check the Emails tab.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun PasswordScreen() {
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    var bad by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current

    fun run() {
        if (busy || pw.isEmpty()) return
        focus.clearFocus()
        val toCheck = pw
        busy = true
        scope.launch {
            try {
                val n = PwnedPasswords.timesSeen(toCheck)
                bad = n > 0
                result = if (n > 0) "Leaked ${NumberFormat.getInstance().format(n)} times. Stop using this password everywhere."
                else "Not found in known leaks. Still use it on one site only."
                pw = ""
            } catch (e: Exception) {
                bad = true; result = e.message
            } finally { busy = false }
        }
    }

    ScrollPage {
        Text("Your password never leaves your phone. Only the first 5 characters of a scrambled version (a SHA-1 hash) are sent to Have I Been Pwned, and the match happens here. Nothing is saved.",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = pw, onValueChange = { pw = it; result = null },
            label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onAny = { run() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(enabled = !busy && pw.isNotEmpty(), onClick = { run() }) { Text(if (busy) "Checking…" else "Check password") }
        result?.let {
            Text(it, style = MaterialTheme.typography.titleMedium,
                color = if (bad) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun BrokersScreen() {
    val ctx = LocalContext.current
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var st by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { name = state.fullName; city = state.city; st = state.stateCode }
    val ready = name.isNotBlank() && city.isNotBlank() && st.length == 2

    ScrollPage {
        Text("People-search sites publish your address, phone, and relatives. Search yourself on each one, then use its opt-out page. They relist people, so Sift reminds you every ${Features.BROKER_RECHECK_DAYS} days.",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(st, { st = it.take(2).uppercase() }, label = { Text("State") }, singleLine = true, modifier = Modifier.weight(0.5f))
        }
        Text("Saved on this phone only.", style = MaterialTheme.typography.bodySmall)

        Brokers.all.forEach { b ->
            val due = Score.brokerDue(state, b.id)
            SectionCard {
                Text(b.name + if (!due) "  ✓" else "", fontWeight = FontWeight.SemiBold)
                Text(b.steps, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = ready, onClick = {
                        scope.launch { store.update { it.copy(fullName = name.trim(), city = city.trim(), stateCode = st.trim()) } }
                        openUrl(ctx, b.searchUrl(name, city, st))
                    }) { Text("Search me") }
                    OutlinedButton(onClick = { openUrl(ctx, b.optOutUrl) }) { Text("Opt out") }
                }
                HorizontalDivider()
                Button(onClick = {
                    scope.launch { store.update { it.copy(brokerDoneAt = it.brokerDoneAt + (b.id to System.currentTimeMillis())) } }
                }) { Text(if (due) "I've opted out" else "Done. Re-check later") }
            }
        }
    }
}

@Composable
fun AccountsScreen() {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }

    fun edit(id: String, f: (AccountEntry) -> AccountEntry) = scope.launch {
        store.update { s -> s.copy(accounts = s.accounts.map { if (it.id == id) f(it) else it }) }
    }

    ScrollPage {
        Text("List your most important accounts (email, bank, phone carrier, shopping). Sift only tracks yes/no answers. It never asks for passwords.",
            style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(input, { input = it }, label = { Text("Account, e.g. Chase") }, singleLine = true, modifier = Modifier.weight(1f))
            Button(enabled = input.isNotBlank(), onClick = {
                val n = input.trim(); input = ""
                scope.launch { store.update { it.copy(accounts = it.accounts + AccountEntry(UUID.randomUUID().toString(), n)) } }
            }) { Text("Add") }
        }
        state.accounts.forEach { a ->
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { scope.launch { store.update { s -> s.copy(accounts = s.accounts.filter { it.id != a.id }) } } }) {
                        Icon(Icons.Filled.Delete, "Remove")
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Two-factor login on", Modifier.weight(1f))
                    Switch(a.has2fa, { v -> edit(a.id) { it.copy(has2fa = v) } })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Unique password", Modifier.weight(1f))
                    Switch(a.uniquePassword, { v -> edit(a.id) { it.copy(uniquePassword = v) } })
                }
            }
        }
    }
}
