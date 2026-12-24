package com.savings.app.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savings.app.designsystem.*
import com.savings.app.domain.PlanType
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(ready: Boolean, onDone: () -> Unit) {
    LaunchedEffect(ready) { if (ready) { delay(350); onDone() } }
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) { alpha.animateTo(1f, tween(300)) }
    Column(
        Modifier.fillMaxSize().graphicsLayer { this.alpha = alpha.value },
        Arrangement.Center, Alignment.CenterHorizontally,
    ) {
        VaultMark(72.dp, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.height(Space.m))
        Text("UVault", style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 1.sp), color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun WelcomeScreen(onRestored: () -> Unit, onContinue: () -> Unit) = Screen {
    Row(Modifier.padding(top = Space.m), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        VaultMark(32.dp, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
        Text("UVault", style = MaterialTheme.typography.titleLarge)
    }
    Column(Modifier.padding(top = Space.l), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("A little,\nevery day.", style = MaterialTheme.typography.displayLarge)
        Text("Set a daily amount, put it aside, and watch the days add up.", style = MaterialTheme.typography.bodyLarge)
        Muted("UVault tracks what you set aside. It never touches your bank, and it works offline.")
    }
    PrimaryButton("Continue", onContinue, Modifier.padding(top = Space.s))
    BackupPanel(canExport = false, onRestored = onRestored)
}

@Composable
fun PlanSelectionScreen(onBack: () -> Unit, onSelect: (PlanType) -> Unit) =
    Screen("Choose your plan", "New plan", onBack) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PlanOption(PlanType.FIXED, "Save the same amount every day.", onSelect)
            PlanOption(PlanType.PROGRESSIVE, "Start small and raise the daily amount gradually.", onSelect)
        }
    }

@Composable
private fun PlanOption(type: PlanType, description: String, onSelect: (PlanType) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surface)
        .clickable(role = Role.Button) { onSelect(type) }.padding(Space.m),
    Arrangement.spacedBy(Space.m), Alignment.CenterVertically,
) {
    val color = MaterialTheme.colorScheme.secondary
    // A small picture of the schedule: level columns, or rising ones.
    Box(Modifier.size(56.dp).background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium),
        Alignment.Center) {
        Canvas(Modifier.size(32.dp, 28.dp)) {
            val slot = size.width / 4
            repeat(4) { i ->
                val h = size.height * if (type == PlanType.FIXED) 0.65f else 0.25f + 0.25f * i
                drawRect(color, Offset(i * slot + slot * 0.175f, size.height - h), Size(slot * 0.65f, h))
            }
        }
    }
    Column(Modifier.weight(1f)) {
        Text(type.title, style = MaterialTheme.typography.titleLarge)
        Muted(description)
    }
    Icon(VaultIcons.Next, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
}
