package com.savings.app.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.savings.app.designsystem.*

/** A labelled block of related rows on one surface. */
@Composable
fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth()) {
    Text(title, Modifier.padding(start = Space.xs, bottom = 6.dp).semantics { heading() },
        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(content = content)
    }
}

/** Thin separator that starts where the row titles start. */
@Composable
fun RowRule() = Box(Modifier.padding(start = 48.dp).fillMaxWidth().height(Dimens.hairline)
    .background(MaterialTheme.colorScheme.outlineVariant))

@Composable
fun SettingsNote(text: String) = Text(text, Modifier.padding(start = Space.xs, top = 6.dp),
    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun SettingsRow(
    icon: ImageVector, title: String, modifier: Modifier = Modifier, value: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) = Row(
    modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = Space.xs)
        .semantics(mergeDescendants = true) {},
    Arrangement.spacedBy(14.dp), Alignment.CenterVertically,
) {
    Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
    Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
    value?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    trailing?.invoke()
}

@Composable
fun SettingsSwitch(icon: ImageVector, title: String, on: Boolean, onChange: (Boolean) -> Unit) =
    SettingsRow(icon, title, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) {
        Switch(on, onCheckedChange = null)
    }

@Composable
fun SettingsLink(icon: ImageVector, title: String, onClick: () -> Unit, value: String? = null, enabled: Boolean = true) =
    SettingsRow(icon, title, Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick), value) {
        Icon(VaultIcons.Next, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
    }
