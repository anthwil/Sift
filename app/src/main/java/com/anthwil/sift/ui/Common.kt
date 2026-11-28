package com.anthwil.sift.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF0E7C6B), onPrimary = Color.White,
    primaryContainer = Color(0xFFCDF3E8), onPrimaryContainer = Color(0xFF00382F),
    secondary = Color(0xFF5465C9), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E6FF), onSecondaryContainer = Color(0xFF14205E),
    tertiary = Color(0xFFD9654B), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE3DA), onTertiaryContainer = Color(0xFF5A1A0B),
    error = Color(0xFFC8473F), errorContainer = Color(0xFFFFE2DF), onErrorContainer = Color(0xFF5C0F0B),
    background = Color(0xFFF4F7F5), onBackground = Color(0xFF17201E),
    surface = Color(0xFFF4F7F5), onSurface = Color(0xFF17201E),
    surfaceVariant = Color(0xFFE3ECE9), onSurfaceVariant = Color(0xFF47534F),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFBFDFC),
    surfaceContainer = Color(0xFFEEF4F2), surfaceContainerHigh = Color(0xFFE8F0ED),
    surfaceContainerHighest = Color(0xFFFFFFFF),
    outline = Color(0xFF8A9893), outlineVariant = Color(0xFFD5E0DC),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6EDCC4), onPrimary = Color(0xFF00382F),
    primaryContainer = Color(0xFF14524A), onPrimaryContainer = Color(0xFFCDF3E8),
    secondary = Color(0xFFB7C2FF), onSecondary = Color(0xFF14205E),
    secondaryContainer = Color(0xFF2E3A82), onSecondaryContainer = Color(0xFFE2E6FF),
    tertiary = Color(0xFFFFB4A1), onTertiary = Color(0xFF5A1A0B),
    tertiaryContainer = Color(0xFF6E3326), onTertiaryContainer = Color(0xFFFFE3DA),
    error = Color(0xFFFFB3AC), errorContainer = Color(0xFF6B2420), onErrorContainer = Color(0xFFFFE2DF),
    background = Color(0xFF0F1715), onBackground = Color(0xFFE2EAE7),
    surface = Color(0xFF0F1715), onSurface = Color(0xFFE2EAE7),
    surfaceVariant = Color(0xFF2B3633), onSurfaceVariant = Color(0xFFB9C7C2),
    surfaceContainerLowest = Color(0xFF0A110F), surfaceContainerLow = Color(0xFF151F1C),
    surfaceContainer = Color(0xFF1A2421), surfaceContainerHigh = Color(0xFF1F2A27),
    surfaceContainerHighest = Color(0xFF1C2724),
    outline = Color(0xFF84928D), outlineVariant = Color(0xFF34413D),
)

private val SiftShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

/** Nunito: a rounded, friendly typeface (SIL Open Font License), bundled as a variable font. */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun nunito(weight: Int) = androidx.compose.ui.text.font.Font(
    com.anthwil.sift.R.font.nunito,
    weight = FontWeight(weight),
    variationSettings = androidx.compose.ui.text.font.FontVariation.Settings(
        androidx.compose.ui.text.font.FontVariation.weight(weight)
    ),
)

private val Nunito = androidx.compose.ui.text.font.FontFamily(
    nunito(400), nunito(500), nunito(600), nunito(700), nunito(800),
)

private val SiftType: androidx.compose.material3.Typography = androidx.compose.material3.Typography().let { t ->
    fun androidx.compose.ui.text.TextStyle.n(w: Int? = null) =
        copy(fontFamily = Nunito, fontWeight = w?.let { FontWeight(it) } ?: fontWeight)
    t.copy(
        displayLarge = t.displayLarge.n(800), displayMedium = t.displayMedium.n(800), displaySmall = t.displaySmall.n(800),
        headlineLarge = t.headlineLarge.n(800), headlineMedium = t.headlineMedium.n(800), headlineSmall = t.headlineSmall.n(800),
        titleLarge = t.titleLarge.n(800), titleMedium = t.titleMedium.n(700), titleSmall = t.titleSmall.n(700),
        bodyLarge = t.bodyLarge.n(500), bodyMedium = t.bodyMedium.n(500), bodySmall = t.bodySmall.n(500),
        labelLarge = t.labelLarge.n(700), labelMedium = t.labelMedium.n(700), labelSmall = t.labelSmall.n(700),
    )
}

@Composable
fun SiftTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = SiftShapes,
        typography = SiftType,
        content = content,
    )
}

/** Soft circular icon badge used across the app. */
@Composable
fun IconBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color, fg: Color, size: Int = 44) {
    androidx.compose.foundation.layout.Box(
        Modifier.size(size.dp).background(bg, androidx.compose.foundation.shape.CircleShape),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) { Icon(icon, null, tint = fg, modifier = Modifier.size((size * 0.52).dp)) }
}

fun openUrl(ctx: Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) { }
}

fun openSettings(ctx: Context, action: String) {
    try {
        ctx.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        if (action != android.provider.Settings.ACTION_SETTINGS) openSettings(ctx, android.provider.Settings.ACTION_SETTINGS)
    }
}

@Composable
fun SectionCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

/** Shown in place of a paid feature for free users. */
@Composable
fun PremiumLock(what: String, onUpgrade: () -> Unit, onTour: (() -> Unit)? = null) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Lock, contentDescription = null)
            Text(what, style = MaterialTheme.typography.bodyLarge)
            Button(onClick = onUpgrade) { Text("Start 7-day free trial") }
            if (onTour != null) androidx.compose.material3.TextButton(onClick = onTour) { Text("See what's included") }
        }
    }
}

/** App-wide snackbar so any screen can show "Removed · Undo". */
val LocalSnackbar = androidx.compose.runtime.staticCompositionLocalOf { androidx.compose.material3.SnackbarHostState() }

/** Numbered step with "Do it" and "Done". Used on email results and the Plan tab. */
@Composable
fun StepCard(number: Int?, task: com.anthwil.sift.logic.FixTask, done: Boolean, onToggle: (String) -> Unit, showDone: Boolean = true) {
    val ctx = LocalContext.current
    val colors = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(
        color = if (done) colors.surfaceContainer.copy(alpha = 0.6f) else colors.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
    ) {
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.Top) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(28.dp).background(if (done) colors.primaryContainer else colors.primary, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = androidx.compose.ui.Alignment.Center,
            ) {
                when {
                    done -> Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = colors.primary)
                    number != null -> Text("$number", color = colors.onPrimary, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    else -> Text("•", color = colors.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    task.title, fontWeight = FontWeight.SemiBold,
                    textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    color = if (done) colors.onSurfaceVariant else colors.onSurface,
                )
                if (!done) Text(task.detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!done) task.link?.let { link ->
                        val openRoute = LocalOpenRoute.current
                        androidx.compose.material3.FilledTonalButton(onClick = { startAction(ctx, link, openRoute) }) {
                            Text(task.linkLabel)
                        }
                    }
                    if (showDone || done) androidx.compose.material3.TextButton(onClick = { onToggle(task.id) }) {
                        if (done) Text("Undo") else {
                            Icon(Icons.Filled.Check, null, Modifier.size(18.dp))
                            Text(" Done")
                        }
                    }
                }
            }
        }
    }
}

/** Lets shared components open a Sift screen, e.g. "app://brokers". Set in MainActivity. */
val LocalOpenRoute = androidx.compose.runtime.staticCompositionLocalOf<(String) -> Unit> { {} }

/** Runs a step's action: a web page, a Sift screen, or carrier-specific help. */
fun startAction(ctx: Context, link: String, openRoute: (String) -> Unit) {
    when {
        link == "app://carrier" -> {
            val tm = ctx.getSystemService(android.telephony.TelephonyManager::class.java)
            val carrier = tm?.networkOperatorName?.takeIf { it.isNotBlank() } ?: "my carrier"
            val q = android.net.Uri.encode("$carrier number lock port out PIN how to set up")
            openUrl(ctx, "https://www.google.com/search?q=$q")
        }
        link.startsWith("app://") -> openRoute(link.removePrefix("app://"))
        else -> openUrl(ctx, link)
    }
}
