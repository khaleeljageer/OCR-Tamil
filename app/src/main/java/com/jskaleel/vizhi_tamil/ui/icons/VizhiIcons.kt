package com.jskaleel.vizhi_tamil.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Rounded stroke icons taken from the redesign mock-ups (24×24 viewport). They are
 * always decorative or paired with a text label / contentDescription by the caller.
 */
object VizhiIcons {
    val Eye by lazy {
        stroke("Eye", "M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12z", circle(12f, 12f, 3.2f))
    }
    val Camera by lazy {
        stroke(
            "Camera",
            "M4 8.5A1.5 1.5 0 0 1 5.5 7H8l1-2h6l1 2h2.5A1.5 1.5 0 0 1 20 8.5v9" +
                "A1.5 1.5 0 0 1 18.5 19h-13A1.5 1.5 0 0 1 4 17.5v-9z",
            circle(12f, 13f, 3.4f),
        )
    }
    val Gallery by lazy {
        stroke(
            "Gallery",
            rect(3.5f, 4.5f, 17f, 15f, 2.5f),
            circle(8.5f, 9.5f, 1.6f),
            "M4 16.5l4.8-4.8a1.7 1.7 0 0 1 2.4 0l6.8 6.8",
        )
    }
    val Pdf by lazy {
        stroke(
            "Pdf",
            "M7 3.5h7l4 4v12a1 1 0 0 1 -1 1H7a1 1 0 0 1 -1-1v-15a1 1 0 0 1 1-1z",
            "M14 3.5V8h4",
            "M9 13h6M9 16h6",
        )
    }
    val Document by lazy {
        stroke(
            "Document",
            "M7 3.5h7l4 4v12a1 1 0 0 1 -1 1H7a1 1 0 0 1 -1-1v-15a1 1 0 0 1 1-1z",
            "M9 13h6M9 16h6",
        )
    }
    val History by lazy { stroke("History", circle(12f, 12f, 8.5f), "M12 7.5V12l3 2") }
    val Home by lazy {
        stroke("Home", "M4 10.5L12 4l8 6.5V19a1 1 0 0 1 -1 1h-4.5v-6h-5v6H5a1 1 0 0 1 -1-1v-8.5z")
    }
    val Settings by lazy {
        stroke(
            "Settings",
            "M4 7h10M18 7h2M4 17h4M12 17h8",
            circle(16f, 7f, 2.2f),
            circle(10f, 17f, 2.2f),
        )
    }
    val Info by lazy { stroke("Info", circle(12f, 12f, 9.5f), "M12 11v6", "M12 7.6v.1") }
    val Help by lazy {
        stroke(
            "Help",
            circle(12f, 12f, 9.5f),
            "M9.3 9.2a2.8 2.8 0 0 1 5.4 1c0 1.9-2.7 2.5-2.7 4.1",
            "M12 17.6v.1",
        )
    }
    val Back by lazy { stroke("Back", "M20 12H5M11 5l-7 7 7 7") }
    val Close by lazy { stroke("Close", "M6 6l12 12M18 6L6 18") }
    val ChevronUp by lazy { stroke("ChevronUp", "M5 15l7-7 7 7") }
    val ChevronDown by lazy { stroke("ChevronDown", "M5 9l7 7 7-7") }
    val ChevronLeft by lazy { stroke("ChevronLeft", "M15 5l-7 7 7 7") }
    val ChevronRight by lazy { stroke("ChevronRight", "M9 5l7 7-7 7") }
    val Speaker by lazy {
        stroke("Speaker", "M11 5L6 9H3v6h3l5 4V5z", "M15.5 8.5a5 5 0 0 1 0 7M18.5 5.5a9 9 0 0 1 0 13")
    }

    /** "Aa" glyph: large A plus small A, for text-size controls. */
    val TextSize by lazy {
        stroke("TextSize", "M3 19L8.5 5l5.5 14", "M5 14h7", "M15 19l3-7.5 3 7.5", "M16.1 16.5h3.8")
    }
    val Replay by lazy {
        // Counter-clockwise circle that curves smoothly into the arrowhead at top-left.
        stroke("Replay", "M3.5 3.5v5h5", "M3.5 12a8.5 8.5 0 1 0 8.5-8.5a9.2 9.2 0 0 0-6.4 2.6L3.5 8.5")
    }
    val Share by lazy {
        stroke(
            "Share",
            circle(18f, 5.5f, 2.3f),
            circle(6f, 12f, 2.3f),
            circle(18f, 18.5f, 2.3f),
            "M8.1 10.8l7.8-4.3M8.1 13.2l7.8 4.3",
        )
    }
    val Copy by lazy {
        stroke(
            "Copy",
            rect(8f, 8f, 12f, 12f, 2f),
            "M16 8V5.5A1.5 1.5 0 0 0 14.5 4h-9A1.5 1.5 0 0 0 4 5.5v9A1.5 1.5 0 0 0 5.5 16H8",
        )
    }
    val Delete by lazy {
        stroke("Delete", "M4 7h16", "M10 11v6M14 11v6", "M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12", "M9 7V4h6v3")
    }
    val Edit by lazy { stroke("Edit", "M4 20h4L19 9l-4-4L4 16v4z", "M13.5 6.5l4 4") }
    val Save by lazy { stroke("Save", "M12 4v11", "M7 10l5 5 5-5", "M5 20h14") }
    val Check by lazy { stroke("Check", "M5 12.5l4.5 4.5L19 7.5") }
    val Search by lazy { stroke("Search", circle(11f, 11f, 6.5f), "M16 16l4 4") }
    val Minus by lazy { stroke("Minus", "M5 12h14") }
    val Plus by lazy { stroke("Plus", "M5 12h14M12 5v14") }
    val Warning by lazy { stroke("Warning", "M12 4L2.5 20h19L12 4z", "M12 10v4.5", "M12 17.5v.1") }
    val Download by lazy { stroke("Download", "M12 4v11", "M7 10l5 5 5-5", "M5 20h14") }
    val Swap by lazy { stroke("Swap", "M4 8h13l-3-3", "M20 16H7l3 3") }

    val More by lazy {
        filled("More", circle(12f, 5f, 1.9f), circle(12f, 12f, 1.9f), circle(12f, 19f, 1.9f))
    }
    val Play by lazy { filled("Play", "M8 5.5l12 6.5-12 6.5v-13z") }
    val Pause by lazy {
        filled("Pause", rect(6f, 5f, 4.5f, 14f, 1.2f), rect(13.5f, 5f, 4.5f, 14f, 1.2f))
    }

    private const val STROKE_WIDTH = 2.3f

    private fun builder(name: String) = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    )

    private fun stroke(name: String, vararg paths: String): ImageVector =
        builder(name).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = STROKE_WIDTH,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    private fun filled(name: String, vararg paths: String): ImageVector =
        builder(name).apply {
            paths.forEach { d ->
                addPath(
                    pathData = PathParser().parsePathString(d).toNodes(),
                    fill = SolidColor(Color.Black),
                )
            }
        }.build()

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun rect(x: Float, y: Float, w: Float, h: Float, r: Float): String =
        "M${x + r} ${y}h${w - 2 * r}a$r $r 0 0 1 $r ${r}v${h - 2 * r}" +
            "a$r $r 0 0 1 ${-r} ${r}h${-(w - 2 * r)}a$r $r 0 0 1 ${-r} ${-r}" +
            "v${-(h - 2 * r)}a$r $r 0 0 1 $r ${-r}z"
}
