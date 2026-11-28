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
    Tool("brokers", "Remove your info from people-search sites", "Find your listings on Spokeo, Whitepages and more, and take them down", Features.BROKERS_PREMIUM),
    Tool("accounts", "Lock down your key accounts", "Track 2-step login and unique passwords on the accounts that matter", Features.ACCOUNTS_PREMIUM),
)

@Composable
fun ProtectScreen(onOpen: (String) -> Unit) {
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
            Text("Ongoing protection: shrink your public footprint and keep your accounts locked down.",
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
