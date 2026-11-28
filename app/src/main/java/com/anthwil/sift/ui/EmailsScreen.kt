package com.anthwil.sift.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.Features
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.MonitoredEmail
import com.anthwil.sift.data.isPremium
import com.anthwil.sift.net.isValidEmail
import com.anthwil.sift.net.XonApi
import kotlinx.coroutines.launch

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun EmailsScreen(onPremium: () -> Unit, onTour: () -> Unit) {
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val focus = LocalFocusManager.current
    val canAdd = state.isPremium || state.emails.size < Features.FREE_EMAIL_LIMIT

    fun check(address: String) {
        val email = address.trim().lowercase()
        if (busy != null || !isValidEmail(email)) return
        focus.clearFocus()
        busy = email; error = null
        scope.launch {
            try {
                val breaches = XonApi.breachesForEmail(email)
                val now = System.currentTimeMillis()
                store.update { s ->
                    val updated = MonitoredEmail(email, breaches, now)
                    val exists = s.emails.any { it.address == email }
                    s.copy(emails = if (exists) s.emails.map { if (it.address == email) updated else it } else s.emails + updated)
                }
                input = ""
            } catch (e: Exception) {
                error = e.message ?: "Something went wrong."
            } finally {
                busy = null
            }
        }
    }

    LazyColumn(
        Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard {
                SectionTitle("Check an email")
                if (canAdd) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it; error = null },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onAny = { check(input) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { check(input) },
                        enabled = busy == null && isValidEmail(input),
                    ) {
                        if (busy != null) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("  Checking…")
                        } else Text("Check")
                    }
                    Text(
                        "Your email is sent straight from your phone to XposedOrNot.com to search known breaches. Sift never sees or stores it on a server.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                } else {
                    Text("Free accounts can check ${Features.FREE_EMAIL_LIMIT} email.")
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        }
        if (!canAdd) item { PremiumLock("Monitor all your email addresses and get alerts when they show up in new breaches.", onPremium, onTour) }

        items(state.emails, key = { it.address }) { email ->
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(email.address, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                    if (busy == email.address) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { check(email.address) }, enabled = busy == null) {
                            Icon(Icons.Filled.Refresh, "Check again")
                        }
                    }
                    IconButton(onClick = {
                        scope.launch { store.update { s -> s.copy(emails = s.emails.filter { it.address != email.address }) } }
                    }) { Icon(Icons.Filled.Delete, "Remove") }
                }
                val n = email.breaches.size
                Text(
                    if (n == 0) "No known breaches. Nice." else "Found in $n breach(es)",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (n == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                if (n > 0 && !state.isPremium) {
                    Text("Start a free trial to see which breaches, what was exposed, and how to fix it.")
                    Button(onClick = onPremium) { Text("See details") }
                }
                if (state.isPremium) {
                    email.breaches.forEach { b ->
                        HorizontalDivider()
                        Text(b.name + (if (b.date.isNotBlank()) " (${b.date})" else ""), fontWeight = FontWeight.SemiBold)
                        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            b.exposedData.forEach { d -> AssistChip(onClick = {}, label = { Text(d) }) }
                        }
                    }
                }
            }
        }
        item { androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp)) }
    }
}
