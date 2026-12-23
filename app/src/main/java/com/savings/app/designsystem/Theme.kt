package com.savings.app.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

object Palette {
    val Forest = Color(0xFF173D32); val Leaf = Color(0xFF28785A); val Cream = Color(0xFFF6F5EF)
    val Night = Color(0xFF121A16); val NightSurface = Color(0xFF1B2721); val Mint = Color(0xFF8FCBB0)
    val Grey = Color(0xFF66706B); val GreyLight = Color(0xFFDDE0DA); val Clay = Color(0xFFB4533C)
}
object Space { val xs = 4.dp; val s = 8.dp; val m = 16.dp; val l = 24.dp; val xl = 40.dp }
object Size { val button = 52.dp; val corner = 12.dp; val maxWidth = 600.dp }

private val Light = lightColorScheme(
    primary = Palette.Forest, onPrimary = Color.White, secondary = Palette.Leaf,
    background = Palette.Cream, onBackground = Palette.Night, surface = Color.White, onSurface = Palette.Night,
    onSurfaceVariant = Palette.Grey, outlineVariant = Palette.GreyLight, error = Palette.Clay,
    secondaryContainer = Color(0xFFDCEBE3), surfaceContainer = Color.White,
    primaryContainer = Palette.Forest, onPrimaryContainer = Palette.Cream, onSecondaryContainer = Palette.Forest,
    surfaceVariant = Color(0xFFECEDE6), outline = Color(0xFF8A938D),
    surfaceContainerLow = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Color(0xFFECEDE6),
)
private val Dark = darkColorScheme(
    primary = Palette.Mint, onPrimary = Palette.Night, secondary = Palette.Mint,
    background = Palette.Night, onBackground = Palette.Cream, surface = Palette.NightSurface, onSurface = Palette.Cream,
    onSurfaceVariant = Color(0xFFA9B4AE), outlineVariant = Color(0xFF34433B), error = Color(0xFFE79A86),
    secondaryContainer = Color(0xFF284237), surfaceContainer = Palette.NightSurface,
    primaryContainer = Color(0xFF1F4537), onPrimaryContainer = Palette.Cream, onSecondaryContainer = Palette.Cream,
    surfaceVariant = Color(0xFF26342D), outline = Color(0xFF75847B),
    surfaceContainerLow = Palette.NightSurface, surfaceContainerHigh = Color(0xFF223029), surfaceContainerHighest = Color(0xFF26342D),
)

private fun number(size: Int) = TextStyle(fontSize = size.sp, lineHeight = (size + 8).sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
private val Type = Typography().let {
    it.copy(displayLarge = number(48), displaySmall = number(32), headlineSmall = number(24),
        headlineMedium = it.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = it.titleMedium.copy(fontWeight = FontWeight.SemiBold))
}
private val Corners = Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp), extraLarge = RoundedCornerShape(20.dp))

@Composable
fun SavingsTheme(dark: Boolean, content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, shapes = Corners, content = content)
