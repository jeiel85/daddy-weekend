package com.jeiel85.daddyweekend.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.domain.Condition
import com.jeiel85.daddyweekend.domain.Course
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Pick
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.Card
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.Item
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.MiniRoute
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.RouteView
import com.jeiel85.daddyweekend.ui.components.SecondaryButton
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

@Composable
fun WeekendScreen(weekend: Weekend, actions: WeekendActions, go: Navigator) {
    val next = weekend.coming.firstOrNull()
    Column(Modifier.fillMaxSize()) {
        TopBar("주말")
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                weekend.unfinished.take(3).forEach { course ->
                    Group(Modifier.padding(bottom = 12.dp)) {
                        Item("${Say.day(course.outing.date, weekend.today)} 다녀왔나요?", course.title, "기록 남기기") { go.finish(course.outing.id) }
                    }
                }
                if (next == null) Suggestions(weekend, go) else NextCourse(next, weekend, actions, go)
                weekend.coming.drop(1).takeIf { it.isNotEmpty() }?.let { rest ->
                    SectionTitle("그다음")
                    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { rest.forEach { CourseCard(it, weekend, go) } }
                }
                if (next != null) Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton("갈 곳 고르기", { go.pick() }, Modifier.weight(1f))
                    SecondaryButton("직접 짜기", { go.editCourse() }, Modifier.weight(1f))
                }
                if (weekend.kept.isNotEmpty()) {
                    SectionTitle("담아 둔 코스", trailing = "${weekend.kept.size}개")
                    Group {
                        weekend.kept.forEachIndexed { i, course ->
                            if (i > 0) Line()
                            Item(course.title, course.stops.joinToString(" → ") { it.name }) { go.course(course.outing.id) }
                        }
                    }
                }
            }
        }
    }
}

/** 정한 것이 없을 때. 아무것도 적지 않은 첫날에도 바로 고를 것이 보인다. */
@Composable
private fun Suggestions(weekend: Weekend, go: Navigator) {
    val date = weekend.days.first { Days.dayOfWeek(it) == 6 || Days.dayOfWeek(it) == 0 }
    val picks = remember(weekend.data, date) { weekend.picks(Condition(date), 0).take(3) }
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("${Days.monthDay(date)} ${Days.weekday(date)}요일,\n아직 정한 것이 없어요", style = MaterialTheme.typography.headlineMedium)
        Text("이런 건 어때요?", Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyLarge, color = LocalInk.current.soft)
    }
    Group {
        picks.forEachIndexed { i, pick -> if (i > 0) Line(); PickRow(pick, null) { open(pick, go) } }
    }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrimaryButton("날씨와 시간으로 고르기", { go.pick(date) }, Modifier.fillMaxWidth())
        SecondaryButton("직접 짜기", { go.editCourse(date = date) }, Modifier.fillMaxWidth())
    }
    if (weekend.data.children.isEmpty()) Group { Item("아이 생일 적기", "나이에 맞는 것만 골라 줘요", onClick = go::children) }
}

internal fun open(pick: Pick, go: Navigator) { if (pick.place != null) go.place(pick.place.id) else go.idea(pick.key) }

@Composable
private fun NextCourse(course: Course, weekend: Weekend, actions: WeekendActions, go: Navigator) {
    val o = course.outing
    val today = o.date == weekend.today
    val now = weekend.clock(course)
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(if (o.started) "지금 다녀오는 중" else dayTitle(o.date, weekend.today), style = MaterialTheme.typography.headlineMedium)
        Text(
            if (o.started) "${Say.clock(course.home(now))} 집 도착" else "${Say.clock(o.start)}에 나가서 ${Say.clock(course.home())}에 집 도착",
            style = MaterialTheme.typography.bodyLarge, color = LocalInk.current.soft,
        )
    }
    Card(Modifier.padding(horizontal = 16.dp).clickable(onClickLabel = "코스 보기") { go.course(o.id) }) {
        if (today) Box(Modifier.padding(vertical = 12.dp)) { RouteView(course, now) }
        else MiniRoute(course.stops.map { it.name }, Modifier.padding(horizontal = 8.dp, vertical = 20.dp))
        if (course.packs.isNotEmpty() && !o.started) {
            Line()
            Text(if (course.packed == course.packs.size) "챙길 것을 모두 챙겼어요" else "챙길 것 ${course.packs.size}개 중 ${course.packed}개 챙김", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (today) DayButton(course, actions, go, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp))
}

/** 나가는 날 누르는 단추 하나. 나서고, 한 곳씩 끝내고, 기록을 남긴다. */
@Composable
fun DayButton(course: Course, actions: WeekendActions, go: Navigator, modifier: Modifier = Modifier) {
    val current = course.current
    when {
        !course.outing.started -> PrimaryButton("출발했어요", { actions.leaveHome(course) }, modifier)
        current != null -> PrimaryButton("'${current.name}' 끝났어요", { actions.finish(current) }, modifier)
        else -> PrimaryButton("다녀온 기록 남기기", { go.finish(course.outing.id) }, modifier)
    }
}

@Composable
private fun CourseCard(course: Course, weekend: Weekend, go: Navigator) = Card(Modifier.clickable(onClickLabel = "코스 보기") { go.course(course.outing.id) }) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(dayTitle(course.outing.date, weekend.today), style = MaterialTheme.typography.titleMedium)
        Text("${Say.clock(course.outing.start)} 출발 · ${Say.clock(course.home())} 집 도착", style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
    }
    MiniRoute(course.stops.map { it.name }, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp))
}

/** "내일 1월 2일 토요일", "1월 9일 토요일" */
internal fun dayTitle(date: String, today: String): String {
    val full = "${Days.monthDay(date)} ${Days.weekday(date)}요일"
    return if (Days.between(today, date) in -1..1) "${Say.day(date, today)} $full" else full
}
