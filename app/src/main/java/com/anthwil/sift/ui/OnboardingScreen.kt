package com.anthwil.sift.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anthwil.sift.SiftApp
import com.anthwil.sift.data.EmailChecker
import com.anthwil.sift.data.MonitoredEmail
import com.anthwil.sift.net.isValidEmail
import kotlinx.coroutines.launch

/**
 * First-launch welcome: two quick intro pages, then the email check itself,
 * so a new user sees a real result in under 30 seconds.
 * onFinish(true) = they checked an email, open their results.
 */
@Composable
fun OnboardingScreen(onFinish: (checked: Boolean) -> Unit) {
    val pager = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme

    Surface(color = colors.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                if (pager.currentPage < 2) TextButton(onClick = { onFinish(false) }) { Text("Skip") }
                else Spacer(Modifier.height(48.dp))
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f), userScrollEnabled = true) { page ->
                when (page) {
                    0 -> Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            IntroPage(
                                Icons.Rounded.Shield, colors.primaryContainer, colors.primary,
                                "Find out if your info has leaked",
                                "Companies get hacked all the time. Sift checks if your email was part of a leak, then shows you how to fix it, one simple step at a time.",
                            )
                        }
                        Column(Modifier.padding(horizontal = 16.dp)) { TextSizePicker() }
                    }
                    1 -> IntroPage(
                        Icons.Rounded.Lock, colors.secondaryContainer, colors.secondary,
                        "Your data stays on your phone",
                        "No account to create. No Sift servers. Everything you add is saved only on this device, and you can delete it any time.",
                    )
                    else -> CheckPage(onFinish)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(16.dp).imePadding(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f)) {
                    repeat(3) { i ->
                        Box(
                            Modifier.padding(3.dp).size(if (i == pager.currentPage) 10.dp else 7.dp)
                                .background(if (i == pager.currentPage) colors.primary else colors.outlineVariant, CircleShape)
                        )
                    }
                }
                if (pager.currentPage < 2) {
                    Button(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                        Text(if (pager.currentPage == 0) "Get started" else "Next")
                    }
                }
            }
        }
    }
}

@Composable
private fun IntroPage(icon: ImageVector, bg: Color, fg: Color, title: String, body: String) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(120.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(60.dp), tint = fg)
        }
        Spacer(Modifier.height(28.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CheckPage(onFinish: (Boolean) -> Unit) {
    val store = SiftApp.instance.store
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val colors = MaterialTheme.colorScheme
    var input by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<MonitoredEmail?>(null) }

    fun check() {
        if (busy || !isValidEmail(input)) return
        focus.clearFocus()
        busy = true; error = null
        scope.launch {
            try { result = EmailChecker.check(store, input) }
            catch (e: Exception) { error = e.message ?: "Something went wrong. Try again." }
            finally { busy = false }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val r = result
        if (r == null) {
            Box(Modifier.size(96.dp).background(colors.tertiaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Search, null, Modifier.size(48.dp), tint = colors.tertiary)
            }
            Text("Let's check your email", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("It takes a few seconds.", color = colors.onSurfaceVariant)
            OutlinedTextField(
                value = input, onValueChange = { input = it; error = null },
                placeholder = { Text("you@example.com") },
                leadingIcon = { Icon(Icons.Rounded.Email, null) },
                singleLine = true, shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onAny = { check() }),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(onClick = { check() }, enabled = !busy && isValidEmail(input), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                    Text("  Checking…")
                } else Text("Check my email", fontWeight = FontWeight.SemiBold)
            }
            error?.let { Text(it, color = colors.error, textAlign = TextAlign.Center) }
            TextButton(onClick = { onFinish(false) }) { Text("I'll do this later") }
        } else {
            val n = r.breaches.size
            val good = n == 0
            Box(
                Modifier.size(120.dp).background(if (good) colors.primaryContainer else colors.tertiaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (good) Icons.Rounded.Celebration else Icons.Rounded.Shield, null, Modifier.size(60.dp),
                    tint = if (good) colors.primary else colors.tertiary)
            }
            Text(
                if (good) "Good news!" else "Found in $n ${if (n == 1) "breach" else "breaches"}",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
            )
            Text(
                if (good) "${r.address} isn't in any known breaches. We'll help you keep it that way."
                else "That's really common, so don't worry. Sift has a few simple steps ready to protect you.",
                textAlign = TextAlign.Center, color = colors.onSurfaceVariant,
            )
            Button(onClick = { onFinish(true) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text(if (good) "Continue" else "Show me what to do", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
