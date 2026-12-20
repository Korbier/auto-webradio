package fr.korbier.autowebradio.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private const val VIEWPORT = 24f

private fun strokeIcon(name: String, path: String, width: Float): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = VIEWPORT, viewportHeight = VIEWPORT)
        .addPath(
            pathData = PathParser().parsePathString(path).toNodes(),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Square
        )
        .build()

private fun fillIcon(name: String, path: String): ImageVector =
    ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = VIEWPORT, viewportHeight = VIEWPORT)
        .addPath(pathData = PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black))
        .build()

/** Icônes à angles droits de l'identité « Affiche » (tracés de la maquette), teintées par la couleur du contenu. */
object AfficheIcons {
    val Edit: ImageVector = strokeIcon("edit", "M4 20l1-4L16 5l3 3L8 19z", 2.4f)
    val Add: ImageVector = strokeIcon("add", "M12 4v16M4 12h16", 3f)
    val Settings: ImageVector =
        strokeIcon("settings", "M4 7h9M17 7h3M4 17h3M11 17h9M13 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0M7 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0", 2.4f)
    val Help: ImageVector = strokeIcon("help", "M9 9a3 3 0 1 1 4.5 2.6c-1 .6-1.5 1.2-1.5 2.4M12 18v.01", 2.8f)
    val Search: ImageVector = strokeIcon("search", "M4 10a6 6 0 1 0 12 0a6 6 0 1 0-12 0M15 15l5 5", 2.8f)
    val Back: ImageVector = strokeIcon("back", "M15 5l-7 7 7 7", 3f)
    val Up: ImageVector = strokeIcon("up", "M5 15l7-7 7 7", 3f)
    val Collapse: ImageVector = strokeIcon("collapse", "M5 9l7 7 7-7", 3f)
    val Delete: ImageVector = strokeIcon("delete", "M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13", 2.6f)
    val Handle: ImageVector = strokeIcon("handle", "M4 7h16M4 12h16M4 17h16", 3f)
    val Tag: ImageVector = strokeIcon("tag", "M4 4h8l8 8-8 8-8-8zM8 8h1", 2.6f)
    val Dice: ImageVector = strokeIcon("dice", "M4 4h16v16H4zM8 8h1M15 8h1M12 12h1M8 16h1M15 16h1", 2.6f)
    val Star: ImageVector = strokeIcon("star", "M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z", 2.4f)
    val Export: ImageVector = strokeIcon("export", "M12 15V4M7 9l5-5 5 5M5 20h14", 2.6f)
    val Check: ImageVector = strokeIcon("check", "M4 12l5 5 11-12", 3.4f)
    val Warning: ImageVector = strokeIcon("warning", "M12 5v9M12 18v1", 3.4f)
    val Play: ImageVector = fillIcon("play", "M6 3L21 12L6 21Z")
    val Pause: ImageVector = fillIcon("pause", "M5 4h5v16H5zM14 4h5v16h-5z")
    val Previous: ImageVector = fillIcon("previous", "M3 4h4v16H3zM21 4L8 12l13 8z")
    val Next: ImageVector = fillIcon("next", "M17 4h4v16h-4zM3 4l13 8L3 20z")
}
