package com.jeiel85.daddyweekend.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind
import com.jeiel85.daddyweekend.data.Where
import com.jeiel85.daddyweekend.domain.BackupJson
import com.jeiel85.daddyweekend.domain.Packs
import com.jeiel85.daddyweekend.domain.PlaceText
import com.jeiel85.daddyweekend.domain.Weekdays
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Card
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Choices
import com.jeiel85.daddyweekend.ui.components.Item
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.LineField
import com.jeiel85.daddyweekend.ui.components.Minutes
import com.jeiel85.daddyweekend.ui.components.NumberField
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.TimeRow
import com.jeiel85.daddyweekend.ui.components.Toggle
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.components.WeekdayRow
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

private val PlaceSaver = Saver<Place, String>({ BackupJson.write(it) }, { BackupJson.place(it) })
private val AGES = listOf(0, 2, 4, 6, 8, 10)
private val UNTIL = listOf(4, 6, 8, 10, Place.MAX_AGE)

/** [shared]는 다른 앱에서 공유한 글. 이름과 주소, 링크를 읽어 채운다. */
@Composable
fun PlaceEditScreen(weekend: Weekend, actions: WeekendActions, go: Navigator, id: Long, shared: String = "") {
    val initial = remember {
        if (id != 0L) weekend.data.places.firstOrNull { it.id == id }
        else PlaceText.read(shared).let { Place(name = it.name, address = it.address, link = it.link) }
    }
    if (initial == null) { LaunchedEffect(Unit) { go.back() }; return }
    var place by rememberSaveable(stateSaver = PlaceSaver) { mutableStateOf(initial) }
    var tried by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    val field = Modifier.padding(horizontal = 16.dp)
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(if (id == 0L) "갈 곳 담기" else "갈 곳 고치기", go::back, close = true)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                LineField(place.name, { place = place.copy(name = it) }, "이름", field, error = if (tried && place.name.isBlank()) "이름을 적어 주세요" else "")
                LineField(place.address, { place = place.copy(address = it) }, "주소", field, help = if (place.link.isNotEmpty()) "공유받은 지도 링크도 함께 담겨요" else "비워 두면 지도에서 이름으로 찾아요")
                Label("무엇")
                Choices(PlaceKind.entries.map { it.label }, place.kind.label, { v -> place = place.copy(kind = PlaceKind.entries.first { it.label == v }) }, field)
                Label("안인가요, 밖인가요")
                Choices(Where.entries.map { it.label }, place.inOut.label, { v -> place = place.copy(inOut = Where.entries.first { it.label == v }) }, field)
                Card(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    Minutes("집에서 가는 길", place.travel, { place = place.copy(travel = it) }, Modifier.padding(start = 16.dp, end = 4.dp))
                    Line()
                    Minutes("머무는 시간", place.stay, { place = place.copy(stay = it) }, Modifier.padding(start = 16.dp, end = 4.dp), min = 5)
                }
                NumberField(place.cost.takeIf { it > 0 }?.toString().orEmpty(), { place = place.copy(cost = it.toIntOrNull() ?: 0) }, "식구 모두 드는 돈", "원", field, help = "모르면 비워 두세요")
                Label("아빠 힘")
                Choices(EFFORTS, EFFORTS[place.effort - 1], { place = place.copy(effort = EFFORTS.indexOf(it) + 1) }, field)
                Label("몇 살부터")
                Choices(AGES.map(::from), from(place.minAge), { v -> AGES.first { from(it) == v }.let { place = place.copy(minAge = it, maxAge = maxOf(place.maxAge, it)) } }, field)
                Label("몇 살까지")
                Choices(UNTIL.filter { it >= place.minAge }.map(::until), until(place.maxAge), { v -> place = place.copy(maxAge = UNTIL.first { until(it) == v }) }, field)
                Label("쉬는 요일")
                WeekdayRow(Weekdays.days(place.closed), field) { place = place.copy(closed = Weekdays.mask(it)) }
                Card(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
                    HourRow("여는 시각", place.open, 10 * 60) { place = place.copy(open = it) }
                    Line()
                    HourRow("닫는 시각", place.close, 18 * 60) { place = place.copy(close = it) }
                    Line()
                    Toggle("예약해야 해요", "", place.booking, field) { place = place.copy(booking = it) }
                }
                LineField(place.pack, { place = place.copy(pack = it) }, "챙길 것", field.padding(top = 8.dp), placeholder = "예: 수영복, 수건", singleLine = false)
                LineField(place.memo, { place = place.copy(memo = it) }, "메모", field.padding(top = 8.dp), placeholder = "예: 뒷문 주차장이 넓어요", singleLine = false)
            }
        }
        Line()
        Centered {
            PrimaryButton(
                "저장",
                {
                    tried = true
                    if (place.name.isBlank()) actions.notify("이름을 적어 주세요") else {
                        saving = true
                        val cleaned = place.copy(name = place.name.trim(), address = place.address.trim(), pack = Packs.split(place.pack).joinToString(", "), memo = place.memo.trim())
                        actions.save(cleaned, { go.back() }, { saving = false })
                    }
                },
                Modifier.fillMaxWidth().padding(16.dp), enabled = !saving,
            )
        }
    }
}

private fun from(age: Int) = if (age == 0) "아기부터" else "${age}살"
private fun until(age: Int) = if (age >= Place.MAX_AGE) "계속" else "${age}살"

@Composable
private fun Label(text: String) = Text(text, Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp), style = MaterialTheme.typography.labelMedium, color = LocalInk.current.soft)

/** 아직 모르면 시각 대신 '적기'가 보인다. */
@Composable
private fun HourRow(label: String, minutes: Int, first: Int, onChange: (Int) -> Unit) {
    if (minutes < 0) Item(label, action = "적기") { onChange(first) }
    else Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { TimeRow(label, minutes, onChange) }
        IconButton({ onChange(-1) }) { Icon(AppIcons.Close, "$label 지우기") }
    }
}
