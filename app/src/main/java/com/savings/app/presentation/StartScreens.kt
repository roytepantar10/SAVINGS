package com.savings.app.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import com.savings.app.designsystem.*
import com.savings.app.domain.PlanType
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(ready: Boolean, onDone: () -> Unit) {
    LaunchedEffect(ready) { if (ready) { delay(350); onDone() } }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(300)) }
    Box(Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value }, Alignment.Center) { Text("SAVINGS", style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 6.sp), color = MaterialTheme.colorScheme.primary) }
}

@Composable
fun WelcomeScreen(onRestored: () -> Unit, onContinue: () -> Unit) = Screen {
    Spacer(Modifier.height(Space.xl))
    Text("A little, every day.", style = MaterialTheme.typography.displaySmall)
    Text("Set a daily amount, put it aside, and watch the days add up.")
    Panel { Muted("SAVINGS tracks what you set aside. It never touches your bank, and it works offline.") }
    Spacer(Modifier.height(Space.l))
    PrimaryButton("Continue", onContinue)
    BackupPanel(canExport = false, onRestored = onRestored)
}

@Composable
fun PlanSelectionScreen(onSelect: (PlanType) -> Unit) = Screen("Choose your plan") {
    PlanCard(PlanType.FIXED, "▮ ▮ ▮ ▮ ▮", "Save the same amount every day.", onSelect)
    PlanCard(PlanType.PROGRESSIVE, "▁ ▂ ▃ ▅ ▇", "Start small and raise the daily amount gradually.", onSelect)
}

@Composable
private fun PlanCard(type: PlanType, shape: String, description: String, onSelect: (PlanType) -> Unit) =
    Surface(onClick = { onSelect(type) }, shape = MaterialTheme.shapes.large,
        color = if (type == PlanType.FIXED) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer) {
        Column(Modifier.fillMaxWidth().padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Text(shape, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
            Text(type.title, style = MaterialTheme.typography.titleLarge)
            Muted(description)
        }
    }
