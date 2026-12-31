package com.jeiel85.daddyweekend.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.domain.Course
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Card
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.Item
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.Thumb
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.components.lineWidth
import com.jeiel85.daddyweekend.ui.theme.LocalInk

@Composable
fun PastScreen(weekend: Weekend, go: Navigator) {
    var year by rememberSaveable { mutableIntStateOf(weekend.today.take(4).toInt()) }
    val inYear = weekend.past.filter { it.outing.date.startsWith("$year") }
    Column(Modifier.fillMaxSize()) {
        TopBar("다녀온 날")
        Centered(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 32.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton({ year-- }, enabled = year > weekend.years.last()) { Icon(AppIcons.Back, "앞 해") }
                        Text("${year}년", style = MaterialTheme.typography.titleLarge)
                        IconButton({ year++ }, enabled = year < weekend.years.first()) { Icon(AppIcons.Forward, "다음 해") }
                    }
                }
                item { YearMap(weekend, year, go) }
                item {
                    val cost = inYear.sumOf { it.outing.cost }
                    Text(
                        if (inYear.isEmpty()) "주말마다 역이 하나씩 있어요. 다녀오면 색이 채워져요." else "나들이 ${inYear.size}번" + if (cost > 0) ", 쓴 돈 ${Say.won(cost)}" else "",
                        Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyLarge,
                    )
                }
                val often = weekend.visits.filter { it.key.isNotEmpty() }.groupingBy { it.key }.eachCount().filter { it.value > 1 }.toList().sortedByDescending { it.second }.mapNotNull { (key, n) -> weekend.pick(key)?.let { it to n } }.take(3)
                if (often.isNotEmpty()) {
                    item { SectionTitle("자주 간 곳") }
                    item { Group { often.forEachIndexed { i, (pick, n) -> if (i > 0) Line(); Item(pick.name, value = "${n}번") { open(pick, go) } } } }
                }
                if (inYear.isNotEmpty()) {
                    item { SectionTitle("기록") }
                    items(inYear, key = { it.outing.id }) { PastRow(it) { go.course(it.outing.id) } }
                }
            }
        }
    }
}

/** 한 해의 주말을 달마다 한 노선으로 그린다. 다녀온 주말의 역이 채워진다. */
@Composable
private fun YearMap(weekend: Weekend, year: Int, go: Navigator) {
    val months = remember(weekend.past, year) { weekend.year(year).groupBy { it.first.substring(5, 7).toInt() }.toList() }
    Card(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            months.chunked(6).forEach { half ->
                Column(Modifier.weight(1f)) { half.forEach { (month, weeks) -> MonthLine(month, weeks, weekend.today, go) } }
            }
        }
    }
}

@Composable
private fun MonthLine(month: Int, weeks: List<Pair<String, List<Course>>>, today: String, go: Navigator) {
    val ink = LocalInk.current
    Row(Modifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        val labelWidth = lineWidth("12월", MaterialTheme.typography.labelSmall) + 4.dp
        Text("${month}월", Modifier.width(labelWidth), style = MaterialTheme.typography.labelSmall, color = ink.soft, maxLines = 1, softWrap = false)
        // 네 번뿐인 달도 역 사이가 같게 다섯 칸으로 나눈다.
        repeat(5) { i ->
            val week = weeks.getOrNull(i)
            val went = week?.second?.isNotEmpty() == true
            val ahead = week != null && Days.plus(week.first, 1) < today == false
            Box(
                Modifier.weight(1f).fillMaxHeight().then(
                    if (went) Modifier.clickable { go.course(week!!.second.first().outing.id) }.semantics { contentDescription = "${Days.monthDay(week!!.first)} 주말, ${week.second.joinToString(", ") { it.title }}" } else Modifier,
                ),
            ) {
                if (week != null) Canvas(Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2, size.height / 2)
                    val rail = if (ahead) ink.line else ink.passed
                    drawLine(rail, Offset(if (i == 0) c.x else 0f, c.y), Offset(if (i == weeks.lastIndex) c.x else size.width, c.y), 3.dp.toPx())
                    if (went) drawCircle(ink.route, 8.dp.toPx(), c)
                    else { drawCircle(rail, 5.dp.toPx(), c); drawCircle(ink.sheet, 3.dp.toPx(), c) }
                }
            }
        }
    }
}

@Composable
private fun PastRow(course: Course, onOpen: () -> Unit) {
    val ink = LocalInk.current
    val o = course.outing
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "기록 보기", onClick = onOpen).padding(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${Days.monthDay(o.date)} ${Days.weekday(o.date)}요일", style = MaterialTheme.typography.bodySmall, color = ink.soft)
            Text(course.title, style = MaterialTheme.typography.titleMedium)
            val again = course.stops.filter { it.liked == Liked.AGAIN }.map { it.name }
            listOfNotNull(again.takeIf { it.isNotEmpty() }?.let { "또 가요: ${it.joinToString(", ")}" }, o.memo.takeIf { it.isNotEmpty() }).forEach {
                Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (o.photo.isNotEmpty()) Thumb(o.photo, null, Modifier.size(76.dp).clip(RoundedCornerShape(10.dp)))
    }
}
