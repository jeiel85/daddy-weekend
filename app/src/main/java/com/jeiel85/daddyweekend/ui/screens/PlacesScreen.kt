package com.jeiel85.daddyweekend.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind
import com.jeiel85.daddyweekend.data.Where
import com.jeiel85.daddyweekend.domain.Ages
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Ideas
import com.jeiel85.daddyweekend.domain.Pick
import com.jeiel85.daddyweekend.domain.Picks
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekdays
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Choice
import com.jeiel85.daddyweekend.ui.components.Empty
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.SecondaryButton
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

private enum class Shelf(val label: String) { MINE("모아 둔 곳"), IDEAS("할 거리") }
private enum class Sift(val label: String) { ALL("전부"), NEW("안 가 본 곳"), IN("실내"), OUT("실외"), FOOD("먹을 곳") }

@Composable
fun PlacesScreen(weekend: Weekend, go: Navigator) {
    var shelf by rememberSaveable { mutableStateOf(if (weekend.data.places.isEmpty()) Shelf.IDEAS else Shelf.MINE) }
    var sift by rememberSaveable { mutableStateOf(Sift.ALL) }
    Column(Modifier.fillMaxSize()) {
        TopBar("갈 곳")
        Centered(Modifier.weight(1f)) {
            Column {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Shelf.entries.forEach { Choice(it.label, it == shelf, { shelf = it }, Modifier.weight(1f)) }
                }
                if (shelf == Shelf.MINE) Mine(weekend, go, sift) { sift = it } else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)) {
                    val (home, out) = Ideas.all.partition { it.travel == 0 }
                    listOf("집에서" to home, "나가서" to out).forEach { (title, ideas) ->
                        item { SectionTitle(title, trailing = "${ideas.size}가지") }
                        item { Group { ideas.forEachIndexed { i, idea -> if (i > 0) Line(); PickRow(Pick.of(idea), null) { go.idea(idea.key) } } } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Mine(weekend: Weekend, go: Navigator, sift: Sift, onSift: (Sift) -> Unit) {
    val all = weekend.data.places
    if (all.isEmpty()) {
        Empty("가 보고 싶은 곳을 모아 두세요", "네이버 지도나 카카오맵에서 장소를 열고 '공유'를 누른 다음 '갈 곳에 담기'를 고르면 이름과 주소가 저절로 적혀요.") {
            SecondaryButton("직접 적기", { go.editPlace() }, Modifier.padding(top = 12.dp))
        }
        return
    }
    val shown = all.filter {
        when (sift) {
            Sift.ALL -> true
            Sift.NEW -> weekend.visitsOf("p${it.id}").isEmpty()
            Sift.IN -> it.inOut != Where.OUT
            Sift.OUT -> it.inOut != Where.IN
            Sift.FOOD -> it.kind == PlaceKind.FOOD
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp)) {
        item {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sift.entries.forEach { Choice(it.label, it == sift, { onSift(it) }) }
            }
        }
        item { SectionTitle("${shown.size}곳") }
        if (shown.isEmpty()) item { Text("여기에 맞는 곳이 없어요", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyLarge, color = LocalInk.current.soft) }
        else item { Group { shown.forEachIndexed { i, place -> if (i > 0) Line(); PickRow(Pick.of(place).copy(why = visited(weekend, "p${place.id}")), null) { go.place(place.id) } } } }
    }
}

private fun visited(weekend: Weekend, key: String): List<String> {
    val visits = weekend.visitsOf(key)
    val last = visits.firstOrNull() ?: return emptyList()
    return listOfNotNull("${visits.size}번 다녀옴", "마지막은 ${Picks.ago(Days.between(last.date, weekend.today))}", last.liked?.label)
}

@Composable
fun PlaceScreen(weekend: Weekend, actions: WeekendActions, go: Navigator, id: Long) {
    val place = weekend.data.places.firstOrNull { it.id == id }
    if (place == null) { LaunchedEffect(Unit) { go.back() }; return }
    val context = LocalContext.current
    Detail(
        weekend, go, Pick.of(place),
        listOfNotNull(
            place.address.takeIf { it.isNotEmpty() }?.let { "주소" to it },
            hours(place)?.let { "여는 때" to it },
            place.closed.takeIf { it != 0 }?.let { "쉬는 요일" to Say.weekdays(Weekdays.days(it)) },
            if (place.booking) "예약" to "해야 해요" else null,
            place.pack.takeIf { it.isNotEmpty() }?.let { "챙길 것" to it },
        ),
        place.memo,
        {
            IconButton({ go.editPlace(id) }) { Icon(AppIcons.Edit, "고치기") }
            IconButton({ actions.delete(place) }) { Icon(AppIcons.Trash, "지우기") }
        },
    ) { SecondaryButton("지도에서 보기", { if (!Outside.map(context, place.name, place.address, place.link)) actions.notify("지도를 열 앱이 없어요") }, Modifier.weight(1f)) }
}

private fun hours(place: Place): String? = when {
    place.open >= 0 && place.close >= 0 -> "${Say.clock(place.open)} – ${Say.clock(place.close)}"
    place.open >= 0 -> "${Say.clock(place.open)}부터"
    place.close >= 0 -> "${Say.clock(place.close)}까지"
    else -> null
}

@Composable
fun IdeaScreen(weekend: Weekend, go: Navigator, key: String) {
    val idea = Ideas.all.firstOrNull { it.key == key }
    if (idea == null) { LaunchedEffect(Unit) { go.back() }; return }
    Detail(
        weekend, go, Pick.of(idea),
        listOfNotNull(
            idea.months.takeIf { it.isNotEmpty() }?.let { "하기 좋은 달" to it.sorted().joinToString(", ") + "월" },
            idea.pack.takeIf { it.isNotEmpty() }?.let { "챙길 것" to it },
        ),
        idea.how, {}, {},
    )
}

/** 모아 둔 곳과 할 거리의 자세한 화면. */
@Composable
private fun Detail(weekend: Weekend, go: Navigator, pick: Pick, facts: List<Pair<String, String>>, text: String, bar: @Composable RowScope.() -> Unit, more: @Composable RowScope.() -> Unit) {
    val ink = LocalInk.current
    val visits = weekend.visitsOf(pick.key)
    Column(Modifier.fillMaxSize()) {
        TopBar("", go::back, actions = bar)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                Text(pick.name, Modifier.padding(horizontal = 20.dp).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                if (text.isNotEmpty()) Text(text, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.bodyLarge)
                val rows = listOfNotNull(
                    "어디" to (if (pick.travel == 0) "집에서" else pick.inOut.label + ", 가는 데 ${Say.length(pick.travel)}"),
                    "걸리는 시간" to Say.length(pick.stay),
                    "비용" to if (pick.cost == 0) "돈 안 들어요" else "${Say.won(pick.cost)}쯤",
                    "나이" to Ages.range(pick.minAge, pick.maxAge),
                    "아빠 힘" to EFFORTS[pick.effort - 1],
                ) + facts
                Group(Modifier.padding(top = 8.dp)) {
                    rows.forEachIndexed { i, (label, value) ->
                        if (i > 0) Line()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 13.dp)) {
                            Text(label, Modifier.width(100.dp), style = MaterialTheme.typography.bodyMedium, color = ink.soft)
                            Text(value, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (visits.isNotEmpty()) {
                    SectionTitle("다녀온 날", trailing = "${visits.size}번")
                    Group {
                        visits.forEachIndexed { i, visit ->
                            if (i > 0) Line()
                            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                                Text(Days.long(visit.date), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(visit.liked?.label.orEmpty(), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }
        Line()
        Centered {
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                more()
                PrimaryButton("코스 짜기", { go.editCourse(keys = listOf(pick.key)) }, Modifier.weight(1f))
            }
        }
    }
}

internal val EFFORTS = listOf("별로 안 들어요", "보통이에요", "많이 들어요")
