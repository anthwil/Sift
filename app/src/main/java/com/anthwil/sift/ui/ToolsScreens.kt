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

