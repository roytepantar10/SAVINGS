package com.savings.app.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

object Space { val xs = 4.dp; val s = 8.dp; val m = 12.dp; val gutter = 16.dp; val l = 20.dp; val xl = 32.dp }
object Dimens { val button = 48.dp; val touch = 48.dp; val maxWidth = 600.dp; val hairline = 1.dp }

/** Colors Material has no role for: day status and the forest "vault" surface. */
@Immutable
data class VaultColors(
    val pending: Color, val vault: Color, val onVault: Color, val onVaultMuted: Color,
    val vaultAccent: Color, val vaultTrack: Color,
)

private val LightVault = VaultColors(
    pending = Color(0xFF855610), vault = Color(0xFF17392C), onVault = Color(0xFFF6F3EA),
    onVaultMuted = Color(0xFFB4C9BB), vaultAccent = Color(0xFFA9CDB6), vaultTrack = Color(0xFF3A5A4B),
)
private val DarkVault = VaultColors(
    pending = Color(0xFFDDB06A), vault = Color(0xFF172B22), onVault = Color(0xFFECE9DF),
    onVaultMuted = Color(0xFF9DB3A5), vaultAccent = Color(0xFFA9CDB6), vaultTrack = Color(0xFF355042),
)

val LocalVaultColors = staticCompositionLocalOf { LightVault }

private val Light = lightColorScheme(
    primary = Color(0xFF17392C), onPrimary = Color(0xFFF6F3EA),
    primaryContainer = Color(0xFF17392C), onPrimaryContainer = Color(0xFFF6F3EA),
    secondary = Color(0xFF4A6B58), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E7DC), onSecondaryContainer = Color(0xFF17392C),
    tertiary = Color(0xFF855610), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF1E4C8), onTertiaryContainer = Color(0xFF3F2A05),
    background = Color(0xFFF5F2E9), onBackground = Color(0xFF16201A),
    surface = Color(0xFFFCFAF4), onSurface = Color(0xFF16201A),
    surfaceVariant = Color(0xFFECE8DC), onSurfaceVariant = Color(0xFF5C625D),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFCFAF4),
    surfaceContainer = Color(0xFFF8F5ED), surfaceContainerHigh = Color(0xFFFCFAF4),
    surfaceContainerHighest = Color(0xFFECE8DC),
    outline = Color(0xFF7A817B), outlineVariant = Color(0xFFE3DED0),
    error = Color(0xFF9E3D2B), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF3DDD5), onErrorContainer = Color(0xFF5A1D10),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFA9CDB6), onPrimary = Color(0xFF10251C),
    primaryContainer = Color(0xFF172B22), onPrimaryContainer = Color(0xFFECE9DF),
    secondary = Color(0xFF8FAF9C), onSecondary = Color(0xFF10251C),
    secondaryContainer = Color(0xFF243329), onSecondaryContainer = Color(0xFFDCEBDF),
    tertiary = Color(0xFFDDB06A), onTertiary = Color(0xFF2F2002),
    tertiaryContainer = Color(0xFF453410), onTertiaryContainer = Color(0xFFF6E3BA),
    background = Color(0xFF0F1412), onBackground = Color(0xFFECE9DF),
    surface = Color(0xFF171E1B), onSurface = Color(0xFFECE9DF),
    surfaceVariant = Color(0xFF222B27), onSurfaceVariant = Color(0xFFA5ABA6),
    surfaceContainerLowest = Color(0xFF0B0F0D), surfaceContainerLow = Color(0xFF141A17),
    surfaceContainer = Color(0xFF171E1B), surfaceContainerHigh = Color(0xFF1C2421),
    surfaceContainerHighest = Color(0xFF222B27),
    outline = Color(0xFF76827A), outlineVariant = Color(0xFF28312D),
    error = Color(0xFFE89C88), onError = Color(0xFF45140A),
    errorContainer = Color(0xFF55261B), onErrorContainer = Color(0xFFFBDAD1),
)

/* Serif (the device's own) for headlines and money, sans for everything else. No bundled fonts. */
private fun serif(size: Int, line: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = size.sp,
    lineHeight = line.sp, letterSpacing = spacing.sp, fontFeatureSettings = "lnum, tnum",
)
private fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = TextStyle(
    fontFamily = FontFamily.SansSerif, fontWeight = weight, fontSize = size.sp,
    lineHeight = line.sp, letterSpacing = spacing.sp, fontFeatureSettings = "tnum",
)

/* Serif is kept for money and the welcome line; headings are sans. */
private val Type = Typography(
    displayLarge = serif(32, 38, -0.3), displayMedium = serif(28, 34, -0.2), displaySmall = serif(24, 30),
    headlineLarge = sans(22, 28, FontWeight.SemiBold), headlineMedium = sans(20, 26, FontWeight.SemiBold),
    headlineSmall = sans(18, 24, FontWeight.SemiBold),
    titleLarge = sans(16, 22, FontWeight.SemiBold), titleMedium = sans(14, 20, FontWeight.SemiBold), titleSmall = sans(13, 18, FontWeight.SemiBold),
    bodyLarge = sans(15, 22), bodyMedium = sans(13, 19), bodySmall = sans(12, 16),
    labelLarge = sans(14, 20, FontWeight.SemiBold), labelMedium = sans(12, 16, FontWeight.Medium),
    labelSmall = sans(11, 16, FontWeight.Medium),
)

private val Corners = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp), extraLarge = RoundedCornerShape(12.dp),
)

@Composable
fun UVaultTheme(dark: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalVaultColors provides if (dark) DarkVault else LightVault) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, shapes = Corners, content = content)
    }
