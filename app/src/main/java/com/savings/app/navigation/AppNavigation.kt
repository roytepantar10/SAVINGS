package com.savings.app.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.compose.*
import com.savings.app.designsystem.*
import com.savings.app.domain.*
import com.savings.app.presentation.*

private val tabs = listOf(
    Triple("home", "Vault", VaultIcons.Home), Triple("calendar", "Calendar", VaultIcons.Calendar),
    Triple("insights", "Insights", VaultIcons.Insights), Triple("settings", "Settings", VaultIcons.Settings),
)
private val tabRoutes = tabs.map { it.first }.toSet()

/** Tabs and launch screens cross-fade; drilling down slides a short way. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isLateral(): Boolean {
    val flat = tabRoutes + "splash"
    return initialState.destination.route in flat && targetState.destination.route in flat
}

@Composable
fun AppNavigation(prefs: UserPreferences?, vm: AppViewModel) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    fun replaceAll(to: String) = nav.navigate(to) { popUpTo(nav.graph.id) { inclusive = true } }
    // Ignores a second tap that lands while the screen is already leaving.
    fun back(from: NavBackStackEntry) { if (from.lifecycle.currentState == Lifecycle.State.RESUMED) nav.popBackStack() }

    val firstRun = prefs?.onboarded != true
    // A goal comes first; once one is set, new plans go straight to the plan choice.
    fun newPlan() = nav.navigate(if (prefs?.goal == null) "goal" else "plans")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        bottomBar = {
            if (route in tabRoutes) TabBar(route) { id ->
                nav.navigate(id) {
                    popUpTo("home") { saveState = true }
                    launchSingleTop = true; restoreState = true
                }
            }
        },
    ) { padding ->
        NavHost(
            nav, "splash", Modifier.padding(padding).consumeWindowInsets(padding).imePadding(),
            enterTransition = {
                if (isLateral()) fadeIn(tween(180)) else fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 12 }
            },
            exitTransition = { fadeOut(tween(120)) },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = {
                if (isLateral()) fadeOut(tween(120)) else fadeOut(tween(160)) + slideOutHorizontally(tween(200)) { it / 12 }
            },
        ) {
            composable("splash") { SplashScreen(ready = prefs != null) { replaceAll(if (prefs?.onboarded == true) "home" else "welcome") } }
            composable("welcome") { WelcomeScreen(onRestored = { replaceAll("home") }) { newPlan() } }
            composable("goal") { entry ->
                if (prefs != null) GoalScreen(prefs.goal, prefs.goalName, firstRun, "Continue", { back(entry) }) { type, name ->
                    vm.setGoal(type, name)
                    nav.navigate("plans")
                }
            }
            composable("goal/edit") { entry ->
                if (prefs != null) GoalScreen(prefs.goal, prefs.goalName, false, "Save goal", { back(entry) }) { type, name ->
                    vm.setGoal(type, name)
                    back(entry)
                }
            }
            composable("plans") { entry -> PlanSelectionScreen(firstRun, onBack = { back(entry) }) { nav.navigate("setup/${it.name}") } }
            composable("setup/{type}") { entry ->
                val type = PlanType.valueOf(entry.arguments?.getString("type") ?: PlanType.FIXED.name)
                PlanSetupScreen(type, firstRun, onBack = { back(entry) }, onCreated = { vm.completeOnboarding(); replaceAll("home") })
            }
            composable("home") {
                if (prefs != null) AskReminderPermission(prefs.reminderOn, vm::setReminder)
                DashboardScreen(prefs?.goal, prefs?.goalName.orEmpty(), { nav.navigate("goal/edit") }, ::newPlan,
                    { nav.navigate("days") }, { nav.navigate("history") })
            }
            composable("plan") { entry ->
                ManagePlanScreen({ back(entry) }, { nav.navigate("days") }, { nav.navigate("history") }, ::newPlan)
            }
            composable("days") { entry -> DaysScreen(onBack = { back(entry) }) }
            composable("history") { entry -> HistoryScreen(onBack = { back(entry) }) }
            composable("calendar") { CalendarScreen { newPlan() } }
            composable("insights") { InsightsScreen { newPlan() } }
            composable("settings") { if (prefs != null) SettingsScreen(prefs, vm::setTheme, vm::setReminder, vm::setColorTheme, vm::setFont,
                { nav.navigate("plan") }, { nav.navigate("history") }) }
        }
    }
}

/** A compact bar. The selected tab gets a soft wash behind its icon. */
@Composable
private fun TabBar(route: String?, onSelect: (String) -> Unit) = Surface(color = MaterialTheme.colorScheme.background) {
    Column(Modifier.navigationBarsPadding().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))) {
        Hairline()
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.Center) {
            tabs.forEach { (id, label, icon) ->
                val on = route == id
                val tint = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                val wash by animateColorAsState(
                    if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, tween(180), label = "wash")
                Column(
                    Modifier.weight(1f).selectable(on, role = Role.Tab) { onSelect(id) }.heightIn(min = 58.dp)
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(Modifier.size(48.dp, 26.dp).background(wash, CircleShape), Alignment.Center) {
                        Icon(icon, null, Modifier.size(22.dp), tint = tint)
                    }
                    Text(label, color = tint, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
        }
    }
}
