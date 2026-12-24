package com.savings.app.designsystem

import com.savings.app.domain.AppFont
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.savings.app.R
import com.savings.app.domain.ColorTheme

object Space { val xs = 4.dp; val s = 8.dp; val m = 16.dp; val gutter = 20.dp; val l = 24.dp; val xl = 40.dp }
object Dimens { val button = 52.dp; val touch = 48.dp; val maxWidth = 600.dp; val hairline = 1.dp }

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

/* Bundled IBM Plex: Serif for headlines and money, Sans for bold text, Mono for normal text. */
private val PlexSerif = FontFamily(Font(R.font.plex_serif_regular, FontWeight.Normal))
private val PlexSans = FontFamily(
    Font(R.font.plex_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plex_sans_bold, FontWeight.Bold),
)
private val PlexMono = FontFamily(
    Font(R.font.plex_mono_regular, FontWeight.Normal),
    Font(R.font.plex_mono_medium, FontWeight.Medium),
    Font(R.font.plex_mono_bold, FontWeight.Bold),
)

private fun typography(font: AppFont): Typography {
    val plex = font == AppFont.PLEX
    // DEFAULT is the app's original look: the device's own serif and sans.
    fun serif(size: Int, line: Int, spacing: Double = 0.0) = TextStyle(
        fontFamily = if (plex) PlexSerif else FontFamily.Serif, fontWeight = FontWeight.Normal, fontSize = size.sp,
        lineHeight = line.sp, letterSpacing = spacing.sp, fontFeatureSettings = "lnum, tnum",
    )
    fun sans(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = TextStyle(
        fontFamily = when {
            !plex -> FontFamily.SansSerif
            weight >= FontWeight.SemiBold -> PlexSans
            else -> PlexMono
        },
        fontWeight = weight, fontSize = size.sp, lineHeight = line.sp, letterSpacing = spacing.sp,
        fontFeatureSettings = "tnum",
    )
    return Typography(
        displayLarge = serif(40, 46, -0.4), displayMedium = serif(36, 42, -0.3), displaySmall = serif(30, 36, -0.2),
        headlineLarge = serif(28, 34), headlineMedium = serif(24, 30), headlineSmall = serif(20, 26),
        titleLarge = serif(18, 24), titleMedium = sans(15, 22, FontWeight.SemiBold), titleSmall = sans(14, 20, FontWeight.SemiBold),
        bodyLarge = sans(16, 25), bodyMedium = sans(14, 21), bodySmall = sans(12, 18),
        labelLarge = sans(14, 20, FontWeight.SemiBold, 0.1), labelMedium = sans(12, 16, FontWeight.Medium, 0.2),
        labelSmall = sans(11, 16, FontWeight.SemiBold, 0.9),
    )
}

private val Corners = Shapes(
    extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(6.dp), medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp), extraLarge = RoundedCornerShape(16.dp),
)

/** The colours that differ between themes; status, error and cream neutrals are shared. */
private class Tone(val deep: Long, val mid: Long, val wash: Long, val soft: Long, val softMid: Long,
                   val night: Long, val nightWash: Long, val muted: Long, val track: Long)

private val ColorTheme.tone get() = when (this) {
    ColorTheme.FOREST -> null
    ColorTheme.OCEAN -> Tone(0xFF15354F, 0xFF3F657F, 0xFFDCE7EE, 0xFFA8C9E0, 0xFF8AAAC2, 0xFF14252F, 0xFF22333F, 0xFFB2C6D6, 0xFF385469)
    ColorTheme.PLUM -> Tone(0xFF46213F, 0xFF7A4B70, 0xFFEEDFE9, 0xFFDDB3D2, 0xFFBE96B4, 0xFF2A1826, 0xFF39252F, 0xFFD3BCCD, 0xFF65465D)
}

/** Fixed preview colour for the Settings swatches. */
val ColorTheme.swatch: Color get() = Color(tone?.deep ?: 0xFF17392C)

@Composable
fun UVaultTheme(dark: Boolean, color: ColorTheme = ColorTheme.OCEAN, font: AppFont = AppFont.DEFAULT,
                content: @Composable () -> Unit) {
    val base = if (dark) Dark else Light
    val baseVault = if (dark) DarkVault else LightVault
    val t = color.tone
    val scheme = if (t == null) base else base.copy(
        primary = Color(if (dark) t.soft else t.deep),
        primaryContainer = Color(if (dark) t.night else t.deep),
        secondary = Color(if (dark) t.softMid else t.mid),
        secondaryContainer = Color(if (dark) t.nightWash else t.wash),
        onSecondaryContainer = Color(if (dark) t.wash else t.deep),
    )
    val vault = if (t == null) baseVault else baseVault.copy(
        vault = Color(if (dark) t.night else t.deep), onVaultMuted = Color(t.muted),
        vaultAccent = Color(t.soft), vaultTrack = Color(t.track),
    )
    val type = remember(font) { typography(font) }
    CompositionLocalProvider(LocalVaultColors provides vault) {
        MaterialTheme(colorScheme = scheme, typography = type, shapes = Corners, content = content)
    }
}
