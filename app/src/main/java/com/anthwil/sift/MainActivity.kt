package com.anthwil.sift

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.anthwil.sift.ui.AccountsScreen
import com.anthwil.sift.ui.BrokersScreen
import com.anthwil.sift.ui.DemoScreen
import com.anthwil.sift.ui.HomeScreen
import com.anthwil.sift.ui.SiftTheme
import com.anthwil.sift.ui.PlanScreen
import com.anthwil.sift.ui.PremiumScreen
import com.anthwil.sift.ui.SettingsScreen
import com.anthwil.sift.ui.ProtectScreen
import com.anthwil.sift.ui.CheckScreen
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import com.anthwil.sift.ui.LocalSnackbar
import com.anthwil.sift.ui.LocalOpenRoute
import com.anthwil.sift.ui.CheckNav
import com.anthwil.sift.ui.OptOutScreen
import com.anthwil.sift.ui.OnboardingScreen
import com.anthwil.sift.data.isPremium
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val st by SiftApp.instance.store.state.collectAsStateWithLifecycle()
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * st.textScale)) {
                SiftTheme { AppRoot() }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Picks up renewals, cancellations, and purchases made elsewhere.
        lifecycleScope.launch { SiftApp.instance.billing.refresh() }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Rounded.Home),
    Tab("check", "Check", Icons.Rounded.Search),
    Tab("plan", "Plan", Icons.Rounded.TaskAlt),
    Tab("protect", "Protect", Icons.Rounded.Shield),
)

private val titles = mapOf(
    "home" to "", "check" to "Check", "plan" to "Your plan", "protect" to "Protect",
    "device" to "Phone checkup", "services" to "Service breaches", "password" to "Password check",
    "brokers" to "People-search sites", "accounts" to "Key accounts", "premium" to "Premium",
    "settings" to "Settings", "demo" to "What Premium includes", "optout" to "Remove my info",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot() {
    val store = SiftApp.instance.store
    val appState by store.state.collectAsStateWithLifecycle()
    val rootScope = rememberCoroutineScope()
    var pendingRoute by rememberSaveable { mutableStateOf<String?>(null) }

    if (!appState.onboarded) {
        OnboardingScreen(onFinish = { checked ->
            pendingRoute = if (checked) "check" else null
            rootScope.launch { store.update { it.copy(onboarded = true) } }
        })
        return
    }

    val snackbar = remember { SnackbarHostState() }
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val isTab = tabs.any { it.route == route }


    fun go(r: String) = nav.navigate(r) { launchSingleTop = true }
    fun goTab(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    LaunchedEffect(pendingRoute) {
        pendingRoute?.let { r -> goTab(r); pendingRoute = null }
    }

    CompositionLocalProvider(LocalSnackbar provides snackbar, LocalOpenRoute provides { r ->
        when {
            r == "check-phone" -> { CheckNav.requested.value = CheckNav.PHONE; goTab("check") }
            r == "brokers" && Features.BROKERS_PREMIUM && !appState.isPremium -> go("premium")
            else -> go(r)
        }
    }) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(titles[route] ?: "Sift", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    if (!isTab) IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                actions = {
                    if (route == "home") IconButton(onClick = { go("settings") }) {
                        Icon(Icons.Filled.Settings, "Settings")
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest, tonalElevation = 0.dp) {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = { goTab(t.route) },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.label, style = MaterialTheme.typography.labelMedium) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer),
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(onEmails = { goTab("check") }, onPlan = { goTab("plan") }, onPremium = { go("premium") }, onTour = { go("demo") }) }
            composable("check") { CheckScreen(onPremium = { go("premium") }, onTour = { go("demo") }, onPlan = { goTab("plan") }) }
            composable("plan") { PlanScreen(onPremium = { go("premium") }, onTour = { go("demo") }) }
            composable("protect") { ProtectScreen(onOpen = { go(it) }) }
            composable("brokers") { BrokersScreen() }
            composable("accounts") { AccountsScreen() }
            composable("premium") { PremiumScreen(onTour = { go("demo") }) }
            composable("optout") { OptOutScreen(onFinished = { nav.popBackStack() }) }
            composable("demo") {
                DemoScreen(
                    onStartTrial = {
                        nav.navigate("premium") {
                            popUpTo("demo") { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    onClose = { nav.popBackStack() },
                )
            }
            composable("settings") { SettingsScreen() }
        }
    }
    }
}
