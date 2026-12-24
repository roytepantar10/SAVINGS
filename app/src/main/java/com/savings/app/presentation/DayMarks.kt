package com.savings.app.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.savings.app.designsystem.*
import com.savings.app.domain.DayStatus

/* One visual language for a day, shared by the dashboard, all-days list and calendar.
 * Status differs by shape as well as colour: filled, ringed, washed, plain. */

val DayStatus.tint: Color
    @Composable get() = when (this) {
        DayStatus.SAVED -> MaterialTheme.colorScheme.secondary
        DayStatus.PENDING -> LocalVaultColors.current.pending
        DayStatus.MISSED -> MaterialTheme.colorScheme.error
        DayStatus.UPCOMING -> MaterialTheme.colorScheme.outline
    }

@Composable
fun Modifier.dayFill(status: DayStatus?): Modifier {
    val shape = MaterialTheme.shapes.small
    return when (status) {
        DayStatus.SAVED -> background(MaterialTheme.colorScheme.primary, shape)
        DayStatus.PENDING -> border(2.dp, status.tint, shape)
        DayStatus.MISSED -> background(MaterialTheme.colorScheme.errorContainer, shape)
        DayStatus.UPCOMING -> border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
        null -> this
    }
}

@Composable
fun dayInk(status: DayStatus?): Color = when (status) {
    DayStatus.SAVED -> MaterialTheme.colorScheme.onPrimary
    DayStatus.MISSED -> MaterialTheme.colorScheme.onErrorContainer
    null -> MaterialTheme.colorScheme.onSurfaceVariant
    else -> MaterialTheme.colorScheme.onSurface
}

@Composable
fun DayTile(weekday: String, number: Int, status: DayStatus?, today: Boolean, modifier: Modifier) =
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(weekday, style = MaterialTheme.typography.labelMedium,
            color = if (today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.fillMaxWidth().heightIn(min = 40.dp).dayFill(status), Alignment.Center) {
            Text("$number", color = dayInk(status), style = MaterialTheme.typography.titleMedium)
        }
        Box(Modifier.size(5.dp).background(if (today) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape))
    }

@Composable
fun StatusLabel(status: DayStatus) = Row(Modifier, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
    Box(Modifier.size(7.dp).background(status.tint, CircleShape))
    Text(status.label, color = status.tint, style = MaterialTheme.typography.labelMedium)
}
