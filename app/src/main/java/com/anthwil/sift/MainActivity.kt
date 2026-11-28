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
import com.anthwil.sift.ui.DeviceScreen
import com.anthwil.sift.ui.EmailsScreen
import com.anthwil.sift.ui.HomeScreen
import com.anthwil.sift.ui.SiftTheme
import com.anthwil.sift.ui.PasswordScreen
import com.anthwil.sift.ui.PlanScreen
import com.anthwil.sift.ui.PremiumScreen
import com.anthwil.sift.ui.ServicesScreen
import com.anthwil.sift.ui.SettingsScreen
import com.anthwil.sift.ui.ToolsScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SiftTheme { AppRoot() } }
    }

    override fun onResume() {
        super.onResume()
        // Picks up renewals, cancellations, and purchases made elsewhere.
        lifecycleScope.launch { SiftApp.instance.billing.refresh() }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("emails", "Emails", Icons.Filled.Email),
    Tab("plan", "Plan", Icons.Filled.CheckCircle),
    Tab("tools", "Tools", Icons.Filled.Build),
)

private val titles = mapOf(
    "home" to "Sift", "emails" to "Emails", "plan" to "Your fix plan", "tools" to "Tools",
    "device" to "Phone checkup", "services" to "Service breaches", "password" to "Password check",
    "brokers" to "Data brokers", "accounts" to "Account inventory", "premium" to "Premium",
    "settings" to "Settings", "demo" to "What Premium includes",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppRoot() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route ?: "home"
    val isTab = tabs.any { it.route == route }

    NotificationPermissionOnce()

    fun go(r: String) = nav.navigate(r) { launchSingleTop = true }
    fun goTab(r: String) = nav.navigate(r) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titles[route] ?: "Sift") },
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
            NavigationBar {
                tabs.forEach { t ->
                    NavigationBarItem(
                        selected = route == t.route,
                        onClick = { goTab(t.route) },
                        icon = { Icon(t.icon, null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(onEmails = { goTab("emails") }, onPlan = { goTab("plan") }, onPremium = { go("premium") }, onTour = { go("demo") }) }
            composable("emails") { EmailsScreen(onPremium = { go("premium") }, onTour = { go("demo") }, onPlan = { goTab("plan") }) }
            composable("plan") { PlanScreen(onPremium = { go("premium") }, onTour = { go("demo") }) }
            composable("tools") { ToolsScreen(onOpen = { go(it) }) }
            composable("device") { DeviceScreen() }
            composable("services") { ServicesScreen() }
            composable("password") { PasswordScreen() }
            composable("brokers") { BrokersScreen() }
            composable("accounts") { AccountsScreen() }
            composable("premium") { PremiumScreen(onTour = { go("demo") }) }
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

/** Asks for notification permission once (Android 13+), so breach alerts can arrive. */
@Composable
private fun NotificationPermissionOnce() {
    if (Build.VERSION.SDK_INT < 33) return
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(state.askedNotificationPermission) {
        if (!state.askedNotificationPermission) {
            store.update { it.copy(askedNotificationPermission = true) }
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
