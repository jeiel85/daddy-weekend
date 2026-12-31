package com.jeiel85.daddyweekend.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** 굵기가 같은 선으로만 그린 아이콘. */
object AppIcons {
    private fun icon(name: String, data: String, filled: Boolean = false, mirror: Boolean = false, width: Float = 1.8f) =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).addPath(
            pathData = addPathNodes(data),
            fill = if (filled) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()

    val More by lazy { icon("more", "M4.5 7h15M4.5 12h15M4.5 17h15") }
    val Plus by lazy { icon("plus", "M12 5v14M5 12h14") }
    val Back by lazy { icon("back", "M15 5l-7 7 7 7", mirror = true) }
    val Forward by lazy { icon("forward", "M9 5l7 7-7 7", mirror = true) }
    val Close by lazy { icon("close", "M6 6l12 12M18 6L6 18") }
    val Check by lazy { icon("check", "M5 12.500l4.500 4.500L19 7") }
    val Trash by lazy { icon("trash", "M4.500 7h15M9.500 7V4h5v3M6.500 7l.8 13h9.400l.8-13M10.300 11v5.500M13.700 11v5.500") }
    val Calendar by lazy { icon("calendar", "M4 5.500h16v15H4zM4 10h16M8 3v4M16 3v4") }
    val Edit by lazy { icon("edit", "M4.500 19.500l1-4L16 5l3 3L8.500 18.500zM13.500 7.500l3 3") }
    val Up by lazy { icon("up", "M5 15l7-7 7 7") }
    val Down by lazy { icon("down", "M5 9l7 7 7-7") }
    val Minus by lazy { icon("minus", "M5 12h14") }
    val Send by lazy { icon("send", "M12 15V4M8 8l4-4 4 4M5 12.500V20h14v-7.500") }
    val Route by lazy { icon("route", "M6 9v6.500a3 3 0 0 0 6 0v-7a3 3 0 0 1 6 0V15M6 4.500a2.200 2.200 0 1 0 0 4.400a2.200 2.200 0 0 0 0-4.400zM18 15.100a2.200 2.200 0 1 0 0 4.400a2.200 2.200 0 0 0 0-4.400z") }
    val Pin by lazy { icon("pin", "M12 21s-6.500-6-6.500-11a6.500 6.500 0 0 1 13 0c0 5-6.500 11-6.500 11zM12 7.700a2.300 2.300 0 1 0 0 4.600a2.300 2.300 0 0 0 0-4.600z") }
}
