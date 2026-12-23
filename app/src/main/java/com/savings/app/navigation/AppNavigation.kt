package com.savings.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.*
import com.savings.app.domain.*
import com.savings.app.presentation.*

private val tabs = listOf(
    Triple("home", "Home", Icons.Default.Home), Triple("calendar", "Calendar", Icons.Default.DateRange),
    Triple("insights", "Insights", Icons.Default.Info), Triple("settings", "Settings", Icons.Default.Settings),
)

@Composable
fun AppNavigation(prefs: UserPreferences?, vm: AppViewModel) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    fun replaceAll(to: String) = nav.navigate(to) { popUpTo(nav.graph.id) { inclusive = true } }

    Scaffold(bottomBar = {
        if (tabs.any { it.first == route }) NavigationBar {
            tabs.forEach { (id, label, icon) ->
                NavigationBarItem(
                    selected = route == id,
                    onClick = {
                        nav.navigate(id) {
                            popUpTo("home") { saveState = true }
                            launchSingleTop = true; restoreState = true
                        }
                    },
                    icon = { Icon(if (route == id) icon else when (id) {
                        "home" -> Icons.Outlined.Home; "calendar" -> Icons.Outlined.DateRange
                        "insights" -> Icons.Outlined.Info; else -> Icons.Outlined.Settings
                    }, null) }, label = { Text(label) },
                )
            }
        }
    }) { padding ->
        NavHost(nav, "splash", Modifier.padding(padding),
            enterTransition = { fadeIn(tween(180)) }, exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(180)) }, popExitTransition = { fadeOut(tween(120)) }) {
            composable("splash") { SplashScreen(ready = prefs != null) { replaceAll(if (prefs?.onboarded == true) "home" else "welcome") } }
            composable("welcome") { WelcomeScreen(onRestored = { replaceAll("home") }) { nav.navigate("plans") } }
            composable("plans") { PlanSelectionScreen { nav.navigate("setup/${it.name}") } }
            composable("setup/{type}") { entry ->
                val type = PlanType.valueOf(entry.arguments?.getString("type") ?: PlanType.FIXED.name)
                PlanSetupScreen(type, onBack = { nav.popBackStack() }, onCreated = { vm.completeOnboarding(); replaceAll("home") })
            }
            composable("home") {
                DashboardScreen({ nav.navigate("plans") }, { nav.navigate("days") }, { nav.navigate("history") })
            }
            composable("days") { DaysScreen() }
            composable("history") { HistoryScreen() }
            composable("calendar") { CalendarScreen { nav.navigate("plans") } }
            composable("insights") { InsightsScreen { nav.navigate("plans") } }
            composable("settings") { if (prefs != null) SettingsScreen(prefs, vm::setTheme, vm::setReminder) }
        }
    }
}
