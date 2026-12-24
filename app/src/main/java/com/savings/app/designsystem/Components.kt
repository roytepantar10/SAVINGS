package com.savings.app.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.savings.app.core.formatMoney
import kotlinx.coroutines.launch

/* ---------- Layout ---------- */

@Composable
fun Screen(
    title: String? = null, eyebrow: String? = null, onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = Dimens.maxWidth).fillMaxWidth()
                .padding(horizontal = Space.gutter, vertical = Space.m),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            if (onBack != null || title != null) PageHeader(title, eyebrow, onBack)
            content()
        }
    }
}

@Composable
fun PageHeader(title: String?, eyebrow: String? = null, onBack: (() -> Unit)? = null) = Column {
    if (onBack != null) IconAction(VaultIcons.Back, "Back", onBack, Modifier.offsetStart())
    eyebrow?.let { Eyebrow(it) }
    title?.let { Text(it, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium) }
}

/** Lines the icon's ink up with the page margin while keeping its 48dp target. */
private fun Modifier.offsetStart() = this.offset(x = (-12).dp)

@Composable
fun Eyebrow(text: String, color: Color = MaterialTheme.colorScheme.secondary, modifier: Modifier = Modifier) =
    Text(text.uppercase(), modifier, color = color, style = MaterialTheme.typography.labelSmall)

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
fun Hairline(color: Color = MaterialTheme.colorScheme.outlineVariant) =
    Box(Modifier.fillMaxWidth().height(Dimens.hairline).background(color))

/** An open editorial section: label, rule, content. No box around it. */
@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth()) {
    Eyebrow(title, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(Space.s))
    Hairline(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f))
    content()
}

/** The one raised container, kept for the thing that needs action or attention. */
@Composable
fun Slip(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Surface(
        modifier.fillMaxWidth(), MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dimens.hairline, MaterialTheme.colorScheme.outlineVariant),
    ) { Column(Modifier.padding(Space.gutter), verticalArrangement = Arrangement.spacedBy(Space.m), content = content) }

@Composable
fun LedgerRow(label: String, value: String, rule: Boolean = true) = Column(Modifier.semantics(mergeDescendants = true) {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), Arrangement.spacedBy(Space.m), Alignment.CenterVertically) {
        Muted(label, Modifier.weight(1f))
        Text(value, Modifier.weight(1.4f), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.End)
    }
    if (rule) Hairline()
}

/** Ruled grid of small figures. */
@Composable
fun FigureGrid(figures: List<Pair<String, String>>, columns: Int = 3) = Column {
    figures.chunked(columns).forEach { row ->
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            repeat(columns) { i ->
                val f = row.getOrNull(i)
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {}
                        .padding(start = if (i == 0) 0.dp else 14.dp, top = 14.dp, bottom = 14.dp, end = Space.xs),
                ) {
                    if (f != null) {
                        Text(f.second, style = MaterialTheme.typography.headlineSmall)
                        Muted(f.first)
                    }
                }
                if (i < columns - 1) Box(Modifier.width(Dimens.hairline).fillMaxHeight().background(MaterialTheme.colorScheme.outlineVariant))
            }
        }
        Hairline()
    }
}

/* ---------- Money ---------- */

/** Displays formatMoney() output with a quieter currency sign and poisha; long values step down in size. */
@Composable
fun Amount(
    minor: Long, modifier: Modifier = Modifier, style: TextStyle = MaterialTheme.typography.displaySmall,
    color: Color = Color.Unspecified,
) {
    val text = formatMoney(minor)
    val scale = when { text.length > 14 -> 0.6f; text.length > 11 -> 0.75f; else -> 1f }
    val main = style.fontSize * scale
    val small = SpanStyle(fontSize = main * 0.6f)
    val dot = text.indexOf('.')
    Text(
        buildAnnotatedString {
            withStyle(small) { append(text.substring(0, 1)) }
            append(text.substring(1, if (dot < 0) text.length else dot))
            if (dot >= 0) withStyle(small) { append(text.substring(dot)) }
        },
        modifier.semantics { contentDescription = text }, color = color,
        style = style.copy(fontSize = main),
    )
}

/* ---------- Actions ---------- */

/** A slight press-in, drawn on the GPU layer so it costs no recomposition of the content. */
@Composable
private fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.975f else 1f, tween(90), label = "press")
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

@Composable
private fun ButtonLabel(text: String, icon: ImageVector?) {
    if (icon != null) { Icon(icon, null, Modifier.size(18.dp)); Spacer(Modifier.width(Space.s)) }
    Text(text, textAlign = TextAlign.Center)
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, danger: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val colors = if (danger) ButtonDefaults.buttonColors(MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.onError)
        else ButtonDefaults.buttonColors()
    Button(onClick, modifier.fillMaxWidth().heightIn(min = Dimens.button).pressScale(source),
        shape = MaterialTheme.shapes.medium, colors = colors, interactionSource = source) { ButtonLabel(text, icon) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    val source = remember { MutableInteractionSource() }
    OutlinedButton(onClick, modifier.fillMaxWidth().heightIn(min = Dimens.button).pressScale(source), enabled = enabled,
        shape = MaterialTheme.shapes.medium, interactionSource = source,
        border = BorderStroke(Dimens.hairline, MaterialTheme.colorScheme.outline)) { ButtonLabel(text, icon) }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    TextButton(onClick, modifier.heightIn(min = Dimens.touch), shape = MaterialTheme.shapes.medium) { Text(text) }

@Composable
fun IconAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    IconButton(onClick, modifier.size(Dimens.touch)) { Icon(icon, label) }

/** Full-width list action. */
@Composable
fun ActionRow(
    icon: ImageVector, title: String, onClick: () -> Unit, detail: String? = null,
    danger: Boolean = false, enabled: Boolean = true,
) {
    val color = (if (danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
        .copy(alpha = if (enabled) 1f else 0.4f)
    Column {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .heightIn(min = 56.dp).padding(vertical = 10.dp),
            Arrangement.spacedBy(Space.m), Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(22.dp), tint = color)
            Column(Modifier.weight(1f)) {
                Text(title, color = color, style = MaterialTheme.typography.titleMedium)
                detail?.let { Muted(it) }
            }
            Icon(VaultIcons.Next, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.outline)
        }
        Hairline()
    }
}

/* ---------- Selection and input ---------- */

/** Joined segments for a small set of exclusive options. */
@Composable
fun <T> Segmented(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) = Row(
    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(Space.xs).height(IntrinsicSize.Min).selectableGroup(),
) {
    options.forEach { option ->
        val on = option == selected
        val fill by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else Color.Transparent, tween(160), label = "segment")
        Box(
            Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp).clip(MaterialTheme.shapes.small).background(fill)
                .selectable(on, role = Role.RadioButton) { onSelect(option) }.padding(horizontal = Space.xs),
            Alignment.Center,
        ) {
            Text(label(option), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelLarge,
                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun Choice(text: String, selected: Boolean, onClick: () -> Unit) = Box(
    Modifier.heightIn(min = Dimens.touch).widthIn(min = 64.dp).clip(MaterialTheme.shapes.small)
        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        .border(Dimens.hairline, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            MaterialTheme.shapes.small)
        .selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = Space.m),
    Alignment.Center,
) {
    Text(text, style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
}

/** Underlined entry with a large serif figure. */
@Composable
fun FigureField(
    label: String, value: String, onChange: (String) -> Unit, decimal: Boolean,
    prefix: String? = null, placeholder: String = "0",
) {
    var focused by remember { mutableStateOf(false) }
    val figure = MaterialTheme.typography.displaySmall.copy(color = MaterialTheme.colorScheme.onSurface)
    BasicTextField(
        value, onChange,
        Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        singleLine = true, textStyle = figure, cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        decorationBox = { field ->
            Column {
                Muted(label)
                Row(Modifier.heightIn(min = Dimens.button), verticalAlignment = Alignment.CenterVertically) {
                    prefix?.let { Text("$it ", style = figure, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Box(Modifier.weight(1f)) {
                        if (value.isEmpty()) Text(placeholder, style = figure, color = MaterialTheme.colorScheme.outline)
                        field()
                    }
                }
                Box(Modifier.fillMaxWidth().height(if (focused) 2.dp else 1.dp)
                    .background(if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
            }
        },
    )
}

/* ---------- Feedback ---------- */

@Composable
fun Tag(text: String, color: Color = MaterialTheme.colorScheme.secondary) = Row(
    Modifier.border(Dimens.hairline, color, CircleShape).padding(horizontal = 10.dp, vertical = Space.xs),
    Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
) {
    Box(Modifier.size(6.dp).background(color, CircleShape))
    Text(text, color = color, style = MaterialTheme.typography.labelMedium)
}

@Composable
fun ErrorNote(text: String) = Text(
    text,
    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.small)
        .padding(horizontal = Space.m, vertical = 12.dp).semantics { liveRegion = LiveRegionMode.Polite },
    color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodyMedium,
)

@Composable
fun EmptyState(title: String, body: String, content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().padding(vertical = Space.xl),
    verticalArrangement = Arrangement.spacedBy(Space.m), horizontalAlignment = Alignment.CenterHorizontally,
) {
    VaultMark(72.dp, MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.secondary)
    Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Muted(body)
    Spacer(Modifier.height(Space.s))
    content()
}

/** Placeholder blocks shown while the database is first read. */
@Composable
fun Skeleton() {
    val alpha = rememberInfiniteTransition(label = "loading")
        .animateFloat(0.45f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "pulse")
    Column(
        Modifier.graphicsLayer { this.alpha = alpha.value }.semantics { contentDescription = "Loading" },
        verticalArrangement = Arrangement.spacedBy(Space.m),
    ) {
        listOf(188, 216, 96).forEach {
            Box(Modifier.fillMaxWidth().height(it.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.large))
        }
    }
}

/* ---------- Sheets ---------- */

/** Bottom sheet. Call [close] to slide it away and then run an action. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultSheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.(close: (() -> Unit) -> Unit) -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    val close: (() -> Unit) -> Unit = { then ->
        if (!closing) {
            closing = true
            scope.launch { state.hide() }.invokeOnCompletion { onDismiss(); then() }
        }
    }
    ModalBottomSheet(onDismiss, sheetState = state, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Space.l).padding(bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            content(close)
        }
    }
}

@Composable
fun Confirm(title: String, text: String, action: String, onConfirm: () -> Unit, onDismiss: () -> Unit, danger: Boolean = false) =
    VaultSheet(title, onDismiss) { close ->
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) { Muted(text) }
        PrimaryButton(action, { close(onConfirm) }, danger = danger)
        QuietButton("Go back", { close {} }, Modifier.fillMaxWidth())
    }
