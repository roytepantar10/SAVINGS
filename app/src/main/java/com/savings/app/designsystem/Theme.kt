package com.savings.app.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

object Space { val xs = 4.dp; val s = 8.dp; val m = 16.dp; val gutter = 20.dp; val l = 24.dp; val xl = 40.dp }
object Dimens { val button = 54.dp; val touch = 48.dp; val maxWidth = 600.dp; val hairline = 1.dp }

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
    secondary = Color(0xFF456F5B), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE6DA), onSecondaryContainer = Color(0xFF17392C),
    tertiary = Color(0xFF855610), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF1E4C8), onTertiaryContainer = Color(0xFF3F2A05),
    background = Color(0xFFF4F1E8), onBackground = Color(0xFF15211B),
    surface = Color(0xFFFBF9F3), onSurface = Color(0xFF15211B),
    surfaceVariant = Color(0xFFEAE6DA), onSurfaceVariant = Color(0xFF566259),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFBF9F3),
    surfaceContainer = Color(0xFFF7F4EC), surfaceContainerHigh = Color(0xFFFBF9F3),
    surfaceContainerHighest = Color(0xFFEAE6DA),
    outline = Color(0xFF727D74), outlineVariant = Color(0xFFD8D3C4),
    error = Color(0xFF9E3D2B), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF3DDD5), onErrorContainer = Color(0xFF5A1D10),
)
private val Dark = darkColorScheme(
    primary = Color(0xFFA9CDB6), onPrimary = Color(0xFF10251C),
    primaryContainer = Color(0xFF172B22), onPrimaryContainer = Color(0xFFECE9DF),
    secondary = Color(0xFF8DB59D), onSecondary = Color(0xFF10251C),
    secondaryContainer = Color(0xFF26392F), onSecondaryContainer = Color(0xFFDCEBDF),
    tertiary = Color(0xFFDDB06A), onTertiary = Color(0xFF2F2002),
    tertiaryContainer = Color(0xFF453410), onTertiaryContainer = Color(0xFFF6E3BA),
    background = Color(0xFF0F1412), onBackground = Color(0xFFECE9DF),
    surface = Color(0xFF171E1B), onSurface = Color(0xFFECE9DF),
    surfaceVariant = Color(0xFF222B27), onSurfaceVariant = Color(0xFFA3AEA6),
    surfaceContainerLowest = Color(0xFF0B0F0D), surfaceContainerLow = Color(0xFF141A17),
    surfaceContainer = Color(0xFF171E1B), surfaceContainerHigh = Color(0xFF1C2421),
    surfaceContainerHighest = Color(0xFF222B27),
    outline = Color(0xFF76827A), outlineVariant = Color(0xFF2E3833),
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

private val Type = Typography(
    displayLarge = serif(48, 56, -0.5), displayMedium = serif(40, 48, -0.4), displaySmall = serif(32, 40, -0.2),
    headlineLarge = serif(30, 38), headlineMedium = serif(28, 36), headlineSmall = serif(22, 30),
    titleLarge = serif(20, 28), titleMedium = sans(16, 22, FontWeight.SemiBold), titleSmall = sans(14, 20, FontWeight.SemiBold),
    bodyLarge = sans(16, 24), bodyMedium = sans(14, 21), bodySmall = sans(12, 18),
    labelLarge = sans(15, 20, FontWeight.SemiBold, 0.2), labelMedium = sans(12, 16, FontWeight.Medium, 0.2),
    labelSmall = sans(11, 16, FontWeight.SemiBold, 1.4),
)

private val Corners = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(16.dp), extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun UVaultTheme(dark: Boolean, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalVaultColors provides if (dark) DarkVault else LightVault) {
        MaterialTheme(colorScheme = if (dark) Dark else Light, typography = Type, shapes = Corners, content = content)
    }
