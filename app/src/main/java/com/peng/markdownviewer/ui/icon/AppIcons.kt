package com.peng.markdownviewer.ui.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Lucide 1.5px 细线图标（纸感方案二），24px 视口 stroke 路径，圆头圆角。
 * Source: lucide-icons (ISC)。多子路径合并为单个 pathData；圆用双弧近似。
 * 颜色经 Icon(tint = ...) 在调用点提供，路径保持中性（黑）。
 */
private const val VIEWPORT = 24f
private const val STROKE = 1.5f

private fun buildIcon(
    name: String,
    d: String,
    autoMirror: Boolean = false,
    filled: Boolean = false,
): ImageVector = ImageVector.Builder(
    name = "AppIcons.$name",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = VIEWPORT,
    viewportHeight = VIEWPORT,
    autoMirror = autoMirror,
).addPath(
    pathData = addPathNodes(d),
    fill = if (filled) SolidColor(Color.Black) else null,
    stroke = SolidColor(Color.Black),
    strokeLineWidth = STROKE,
    strokeLineCap = StrokeCap.Round,
    strokeLineJoin = StrokeJoin.Round,
).build()

private fun circle(cx: Float, cy: Float, r: Float): String =
    "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0"

object AppIcons {

    val ArrowLeft: ImageVector by lazy {
        buildIcon(name = "ArrowLeft", autoMirror = true, d = "M12 19l-7-7 7-7M19 12H5")
    }

    val Star: ImageVector by lazy {
        buildIcon(
            name = "Star",
            filled = true,
            d = "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z",
        )
    }

    val StarBorder: ImageVector by lazy {
        buildIcon(
            name = "StarBorder",
            d = "M12 2l3.09 6.26L22 9.27l-5 4.87 1.18 6.88L12 17.77l-6.18 3.25L7 14.14 2 9.27l6.91-1.01L12 2z",
        )
    }

    val ShareNetwork: ImageVector by lazy {
        buildIcon(
            name = "ShareNetwork",
            d = circle(18f, 5f, 3f) + circle(6f, 12f, 3f) + circle(18f, 19f, 3f) +
                "M8.59 13.51l6.83 3.98M15.41 6.51l-6.82 3.98",
        )
    }

    val FilePdf: ImageVector by lazy {
        buildIcon(
            name = "FilePdf",
            d = "M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7zM14 2v4a2 2 0 0 0 2 2h4",
        )
    }

    val FileText: ImageVector by lazy {
        buildIcon(
            name = "FileText",
            d = "M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7zM14 2v4a2 2 0 0 0 2 2h4M10 9H8M16 13H8M16 17H8",
        )
    }

    val Code: ImageVector by lazy {
        buildIcon(name = "Code", d = "M16 18l6-6-6-6M8 6l-6 6 6 6")
    }

    val TextT: ImageVector by lazy {
        buildIcon(name = "TextT", d = "M4 7V4h16v3M9 20h6M12 4v16")
    }

    val TextAa: ImageVector by lazy {
        buildIcon(
            name = "TextAa",
            d = "M12 7v14M3 18a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1h5a4 4 0 0 1 4 4 4 4 0 0 1 4-4h5a1 1 0 0 1 1 1v13a1 1 0 0 1-1 1h-6a3 3 0 0 0-3 3 3 3 0 0 0-3-3z",
        )
    }

    val GearSix: ImageVector by lazy {
        buildIcon(
            name = "GearSix",
            d = "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z" +
                circle(12f, 12f, 3f),
        )
    }

    val MagnifyingGlass: ImageVector by lazy {
        buildIcon(name = "MagnifyingGlass", d = circle(11f, 11f, 8f) + "M21 21l-4.3-4.3")
    }

    val FloppyDisk: ImageVector by lazy {
        buildIcon(
            name = "FloppyDisk",
            d = "M19 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11l5 5v11a2 2 0 0 1-2 2zM17 21v-8H7v8M7 3v5h8",
        )
    }

    val DeviceMobile: ImageVector by lazy {
        buildIcon(
            name = "DeviceMobile",
            d = "M5 4a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2z" + circle(12f, 18f, 0.5f),
        )
    }

    val DotsThreeVertical: ImageVector by lazy {
        buildIcon(
            name = "DotsThreeVertical",
            d = circle(12f, 5f, 1f) + circle(12f, 12f, 1f) + circle(12f, 19f, 1f),
        )
    }

    val Sun: ImageVector by lazy {
        buildIcon(
            name = "Sun",
            d = circle(12f, 12f, 4f) +
                "M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41",
        )
    }

    val Moon: ImageVector by lazy {
        buildIcon(name = "Moon", d = "M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9z")
    }

    val FolderOpen: ImageVector by lazy {
        buildIcon(
            name = "FolderOpen",
            d = "M6 14l1.5-2.9A2 2 0 0 1 9.24 10H20a2 2 0 0 1 1.94 2.5l-1.54 6a2 2 0 0 1-1.95 1.5H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H18a2 2 0 0 1 2 2v2",
        )
    }

    val Trash: ImageVector by lazy {
        buildIcon(
            name = "Trash",
            d = "M3 6h18M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M10 11v6M14 11v6",
        )
    }

    val Copy: ImageVector by lazy {
        buildIcon(
            name = "Copy",
            d = "M10 8h10a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H10a2 2 0 0 1-2-2V10a2 2 0 0 1 2-2zM4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2",
        )
    }

    val X: ImageVector by lazy {
        buildIcon(name = "X", d = "M18 6L6 18M6 6l12 12")
    }

    val Plus: ImageVector by lazy {
        buildIcon(name = "Plus", d = "M5 12h14M12 5v14")
    }

    val PaperPlaneTilt: ImageVector by lazy {
        buildIcon(name = "PaperPlaneTilt", autoMirror = true, d = "M22 2L11 13M22 2l-7 20-4-9-9-4z")
    }

    val List: ImageVector by lazy {
        buildIcon(
            name = "List",
            autoMirror = true,
            d = "M3 6h.01M3 12h.01M3 18h.01M8 6h13M8 12h13M8 18h13",
        )
    }

    val Article: ImageVector by lazy {
        buildIcon(
            name = "Article",
            autoMirror = true,
            d = "M4 19.5A2.5 2.5 0 0 1 6.5 17H20M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z",
        )
    }

    val Tag: ImageVector by lazy {
        buildIcon(name = "Tag", d = "M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82zM7 7h.01")
    }

    val Check: ImageVector by lazy {
        buildIcon(name = "Check", d = "M20 6L9 17l-5-5")
    }

    val CaretRight: ImageVector by lazy {
        buildIcon(name = "CaretRight", d = "M9 18l6-6-6-6")
    }

    val CaretUp: ImageVector by lazy {
        buildIcon(name = "CaretUp", d = "M18 15l-6-6-6 6")
    }

    val CaretDown: ImageVector by lazy {
        buildIcon(name = "CaretDown", d = "M6 9l6 6 6-6")
    }

    val Scale: ImageVector by lazy {
        buildIcon(
            name = "Scale",
            d = "M16 16l3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1zM2 16l3-8 3 8c-.87.65-1.92 1-3 1s-2.13-.35-3-1zM7 21h10M12 3v18M3 7h2c2 0 5-1 7-2 2 1 5 2 7 2h2",
        )
    }
}
