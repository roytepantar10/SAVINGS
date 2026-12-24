package com.savings.app.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.savings.app.designsystem.*
import com.savings.app.domain.GoalType

private const val MAX_GOAL_NAME = 30

/** Where the first-time setup stands: goal, plan, amount. */
@Composable
fun SetupSteps(current: Int) = Row(
    Modifier.fillMaxWidth().semantics(mergeDescendants = true) { contentDescription = "Step $current of 3" },
    verticalAlignment = Alignment.CenterVertically,
) {
    (1..3).forEach { n ->
        val reached = n <= current
        Box(
            Modifier.size(32.dp).background(
                if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, CircleShape),
            Alignment.Center,
        ) {
            Text("$n", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.titleSmall,
                color = if (reached) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (n < 3) Box(Modifier.weight(1f).padding(horizontal = Space.s).height(3.dp).background(
            if (n < current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant, CircleShape))
    }
}

@Composable
fun GoalScreen(
    current: GoalType?, currentName: String, firstRun: Boolean, action: String,
    onBack: () -> Unit, onSave: (GoalType, String) -> Unit,
) = Screen("What are you saving for?", onBack = onBack) {
    var picked by rememberSaveable { mutableStateOf(current?.name) }
    var name by rememberSaveable { mutableStateOf(currentName) }
    val goal = GoalType.entries.firstOrNull { it.name == picked }

    if (firstRun) SetupSteps(1)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GoalType.entries.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), Arrangement.spacedBy(12.dp)) {
                row.forEach { item ->
                    val on = item == goal
                    Column(
                        Modifier.weight(1f).fillMaxHeight().clip(MaterialTheme.shapes.large)
                            .background(if (on) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surface)
                            .border(BorderStroke(2.dp, if (on) MaterialTheme.colorScheme.primary else Color.Transparent),
                                MaterialTheme.shapes.large)
                            .selectable(on, role = Role.RadioButton) { picked = item.name }
                            .heightIn(min = 88.dp).padding(12.dp),
                        Arrangement.spacedBy(Space.xs, Alignment.CenterVertically), Alignment.CenterHorizontally,
                    ) {
                        Text(item.emoji, Modifier.clearAndSetSemantics {}, fontSize = 30.sp)
                        Text(item.title, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    if (goal == GoalType.OTHER) OutlinedTextField(
        name, { name = it.take(MAX_GOAL_NAME) }, Modifier.fillMaxWidth(),
        label = { Text("Goal name (optional)") }, singleLine = true, shape = MaterialTheme.shapes.medium,
    )
    Button(
        { goal?.let { onSave(it, if (it == GoalType.OTHER) name.trim() else "") } },
        Modifier.fillMaxWidth().heightIn(min = Dimens.button), enabled = goal != null,
        shape = MaterialTheme.shapes.medium,
    ) { Text(action) }
}
