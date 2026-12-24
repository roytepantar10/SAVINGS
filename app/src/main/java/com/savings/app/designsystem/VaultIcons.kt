package com.savings.app.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** UVault's own line icons: 24dp grid, 1.7 stroke, round joins. */
object VaultIcons {
    private fun icon(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        ).build()

    val Bell by lazy { icon("bell", "M6 17v-6a6 6 0 0 1 12 0v6 M4.5 17h15 M10 20h4") }
    val Sound by lazy { icon("sound", "M4 9.5h4l5-4v13l-5-4H4z M16.5 9a4 4 0 0 1 0 6") }
    val Vibrate by lazy { icon("vibrate", "M8.5 4.5h7v15h-7z M4.5 9v6 M19.5 9v6") }
    val Taka by lazy { icon("taka", "M8 5.5a2 2 0 0 1 2 2V16a3 3 0 0 0 3 3c3 0 4.500-3 4.500-6h-2 M6.500 11h8") }
    val Info by lazy { icon("info", "M12 4a8 8 0 1 0 .01 0 M12 11v5 M12 8h.01") }
    val Person by lazy { icon("person", "M12 4.5a3.5 3.5 0 1 0 .01 0 M5 20c0-8 14-8 14 0") }
    val Instagram by lazy { icon("instagram", "M5 5h14v14H5z M12 8.5a3.5 3.5 0 1 0 .01 0 M16 7.5h.01") }
    val Mail by lazy { icon("mail", "M4 6h16v12H4z M4 7l8 6 8-6") }
    val Font by lazy { icon("font", "M5 19L12 5l7 14 M7.5 14h9") }
    val Home by lazy { icon("home", "M4 5h16v14H4z M12 9a3 3 0 1 0 .01 0 M12 9V7.5 M7 19v2 M17 19v2") }
    val Calendar by lazy { icon("calendar", "M4 6h16v14H4z M4 10.5h16 M8.5 3.5v4 M15.5 3.5v4") }
    val Insights by lazy { icon("insights", "M4 20h16 M7 16v-5 M12 16V5 M17 16V9") }
    val Settings by lazy { icon("settings", "M4 8h9 M17 8h3 M15 6v4 M4 16h3 M11 16h9 M9 14v4") }
    val Back by lazy { icon("back", "M19 12H5 M11 6l-6 6 6 6") }
    val Previous by lazy { icon("previous", "M14.5 6l-6 6 6 6") }
    val Globe by lazy { icon("globe", "M12 4a8 8 0 1 0 .01 0 M4 12h16 M12 4c-5 4.500-5 11.500 0 16 M12 4c5 4.500 5 11.500 0 16") }
    val Next by lazy { icon("next", "M9.5 6l6 6-6 6") }
    val Check by lazy { icon("check", "M5 12.5l4.5 4.5L19 7.5") }
    val Pause by lazy { icon("pause", "M9 6v12 M15 6v12") }
    val Play by lazy { icon("play", "M8 5.5l10 6.5-10 6.5z") }
    val Plus by lazy { icon("plus", "M12 5v14 M5 12h14") }
    val Close by lazy { icon("close", "M6 6l12 12 M18 6L6 18") }
    val List by lazy { icon("list", "M9 7h11 M9 12h11 M9 17h11 M4.5 7h.01 M4.5 12h.01 M4.5 17h.01") }
    val History by lazy { icon("history", "M5 8a8 8 0 1 1-1 4 M4.5 4v4.5H9 M12 8v4.5l3 1.8") }
    val Clock by lazy { icon("clock", "M12 4a8 8 0 1 0 .01 0 M12 8v4.5l3 1.8") }
    val Export by lazy { icon("export", "M12 15V4 M8 8l4-4 4 4 M5 14v6h14v-6") }
    val Restore by lazy { icon("restore", "M12 4v11 M8 11l4 4 4-4 M5 14v6h14v-6") }
}
