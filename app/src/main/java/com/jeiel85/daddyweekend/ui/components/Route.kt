package com.jeiel85.daddyweekend.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.domain.Course
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.ui.theme.LocalInk

private enum class Mark { HOME, STOP, HERE, PASSED, NONE }

private val RAIL = 28.dp
private val STATION_Y = 20.dp

private fun DrawScope.station(mark: Mark, at: Offset, route: Color, passed: Color, sheet: Color, ink: Color) {
    val r = 8.dp.toPx()
    when (mark) {
        Mark.NONE -> Unit
        Mark.HOME -> drawRoundRect(ink, Offset(at.x - r, at.y - r), Size(r * 2, r * 2), CornerRadius(4.dp.toPx()))
        Mark.STOP -> { drawCircle(ink, r + 1.dp.toPx(), at); drawCircle(sheet, r - 2.5f.dp.toPx(), at) }
        Mark.HERE -> { drawCircle(route, r + 4.dp.toPx(), at); drawCircle(sheet, r - 3.dp.toPx(), at) }
        Mark.PASSED -> { drawCircle(passed, r, at); drawCircle(sheet, r - 3.dp.toPx(), at) }
    }
}

/** 시각, 노선, 글이 나란히 놓이는 한 줄. [top]과 [bottom]은 역 위아래 노선의 색이고 없으면 그리지 않는다. */
@Composable
private fun RouteRow(clock: String, mark: Mark, top: Color?, bottom: Color?, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val ink = LocalInk.current
    val clockWidth = lineWidth("오전 10:00", MaterialTheme.typography.titleSmall)
    Row(modifier.fillMaxWidth().padding(start = 12.dp).height(IntrinsicSize.Min)) {
        Text(
            clock, Modifier.width(clockWidth).padding(top = 9.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End, maxLines = 1, softWrap = false,
            color = if (mark == Mark.PASSED) ink.soft else ink.ink,
        )
        Canvas(Modifier.padding(horizontal = 6.dp).width(RAIL).fillMaxHeight()) {
            val x = size.width / 2
            val y = if (mark == Mark.NONE) size.height / 2 else STATION_Y.toPx()
            val thick = 7.dp.toPx()
            // 줄 높이가 화소에 딱 맞지 않으면 이음매가 비쳐 1px씩 겹친다.
            if (top != null) drawLine(top, Offset(x, -1f), Offset(x, y), thick)
            if (bottom != null) drawLine(bottom, Offset(x, y), Offset(x, size.height + 1f), thick)
            station(mark, Offset(x, y), ink.route, ink.passed, ink.sheet, ink.ink)
        }
        content()
    }
}

/** 하루를 한 줄 노선으로 그린다. [now]가 있으면 지나온 곳은 회색이고 지금 있는 곳이 크다. */
@Composable
fun RouteView(course: Course, now: Int?, modifier: Modifier = Modifier, onStop: ((Stop) -> Unit)? = null, below: @Composable ColumnScope.(Stop) -> Unit = {}) {
    val ink = LocalInk.current
    val started = course.outing.started
    val done = course.outing.done
    val slots = course.slots(now)
    val here = if (started && !done) course.current else null
    fun rail(passed: Boolean) = if (passed) ink.passed else ink.route
    Column(modifier.fillMaxWidth()) {
        RouteRow(Say.clock(course.outing.start), Mark.HOME, null, if (slots.isEmpty()) null else rail(started && !done && course.stops.first().left >= 0)) {
            Text(if (started) "집에서 출발했어요" else "집에서 출발", Modifier.padding(top = 9.dp, bottom = 14.dp), style = MaterialTheme.typography.bodyMedium)
        }
        slots.forEach { slot ->
            val stop = slot.stop
            val passed = started && !done && stop.left >= 0
            if (stop.travel > 0) Travel(stop.travel, rail(passed))
            RouteRow(
                Say.clock(slot.arrive), if (passed) Mark.PASSED else if (stop === here) Mark.HERE else Mark.STOP, rail(passed), rail(passed),
                if (onStop == null) Modifier else Modifier.clickable(onClickLabel = "자세히") { onStop(stop) },
            ) {
                Column(Modifier.weight(1f).heightIn(min = 52.dp).padding(top = 7.dp, bottom = 14.dp, end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stop.name, style = MaterialTheme.typography.titleMedium, color = if (passed) ink.soft else ink.ink)
                    val lines = listOfNotNull(
                        if (passed) "${Say.clock(slot.leave)}에 끝냈어요" else "${Say.length(stop.stay)} 머물기" + if (slot.leave - slot.arrive != stop.stay) " · ${Say.clock(slot.leave)}까지" else "",
                        if (stop.fixed >= 0 && !passed) "예약 ${Say.clock(stop.fixed)}" + (if (slot.wait > 0) " · ${Say.length(slot.wait)} 기다려요" else "") else null,
                        stop.liked?.label,
                    )
                    lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = ink.soft) }
                    below(stop)
                }
            }
        }
        if (slots.isNotEmpty()) {
            if (course.outing.back > 0) Travel(course.outing.back, ink.route)
            RouteRow(Say.clock(course.home(now)), Mark.HOME, ink.route, null) {
                Text("집 도착", Modifier.padding(top = 9.dp, bottom = 9.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun Travel(minutes: Int, rail: Color) = RouteRow("", Mark.NONE, rail, rail, Modifier.heightIn(min = 34.dp)) {
    Text("이동 ${Say.length(minutes)}", Modifier.align(Alignment.CenterVertically).padding(vertical = 6.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
}

/** 카드 안에 눕혀 그린 노선. */
@Composable
fun MiniRoute(names: List<String>, modifier: Modifier = Modifier) {
    val ink = LocalInk.current
    val shown = if (names.size <= 4) names else names.take(3) + "외 ${names.size - 3}곳"
    Row(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = "들를 곳: ${names.joinToString(", ")}" }) {
        shown.forEachIndexed { i, name ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Canvas(Modifier.fillMaxWidth().height(20.dp)) {
                    val c = Offset(size.width / 2, size.height / 2)
                    // 한 곳뿐이어도 노선이 보이게 양옆으로 조금 뻗는다.
                    val stub = 26.dp.toPx()
                    drawLine(ink.route, Offset(if (i == 0) (c.x - stub).coerceAtLeast(0f) else 0f, c.y), Offset(if (i == shown.lastIndex) (c.x + stub).coerceAtMost(size.width) else size.width, c.y), 7.dp.toPx())
                    station(Mark.STOP, c, ink.route, ink.passed, ink.sheet, ink.ink)
                }
                Text(name, Modifier.padding(horizontal = 4.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** 가기 전에 걸리는 것. */
@Composable
fun Warnings(items: List<String>, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(LocalInk.current.fill).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("확인해 주세요", style = MaterialTheme.typography.titleSmall)
        items.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}
