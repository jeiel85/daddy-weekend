package com.jeiel85.daddyweekend.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.domain.Condition
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Energy
import com.jeiel85.daddyweekend.domain.Pick
import com.jeiel85.daddyweekend.domain.Room
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weather
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Choice
import com.jeiel85.daddyweekend.ui.components.Empty
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.components.lineWidth
import com.jeiel85.daddyweekend.ui.theme.LocalInk

/** 그날 조건에 맞는 것을 골라 준다. 여러 개를 표시하면 이어서 코스가 된다. */
@Composable
fun PickScreen(weekend: Weekend, go: Navigator, from: String) {
    var date by rememberSaveable { mutableStateOf(from.ifEmpty { weekend.days.first { Days.dayOfWeek(it) == 6 || Days.dayOfWeek(it) == 0 } }) }
    var weather by rememberSaveable { mutableStateOf(Weather.CLEAR) }
    var room by rememberSaveable { mutableStateOf(Room.HALF) }
    var energy by rememberSaveable { mutableStateOf(Energy.MID) }
    var turn by rememberSaveable { mutableIntStateOf(0) }
    var chosen by rememberSaveable(stateSaver = listSaver({ it }, { it })) { mutableStateOf(listOf<String>()) }
    val picks = remember(weekend.data, weekend.today, date, weather, room, energy, turn) { weekend.picks(Condition(date, weather, room, energy), turn) }
    Column(Modifier.fillMaxSize()) {
        TopBar("갈 곳 고르기", go::back)
        Centered(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Ask("언제", (weekend.days + date).distinct().sorted(), date, { dayChip(it, weekend.today) }) { date = it }
                        Ask("날씨", Weather.entries, weather, { it.label }) { weather = it }
                        Ask("시간", Room.entries, room, { it.label }) { room = it }
                        Ask("아빠 체력", Energy.entries, energy, { it.label }) { energy = it }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("맞는 것 ${picks.size}개", Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleSmall)
                        if (picks.size > 5) TextButton({ turn++ }) { Text("순서 바꾸기", color = LocalInk.current.ink) }
                    }
                }
                if (picks.isEmpty()) item { Empty("조건에 맞는 것이 없어요", "시간이나 체력을 한 칸 늘려 보세요. '갈 곳' 탭에 가 보고 싶은 곳을 담아 두면 여기에서 함께 골라요.") }
                else item {
                    Group {
                        picks.take(SHOWN).forEachIndexed { i, pick ->
                            if (i > 0) Line()
                            PickRow(pick, pick.key in chosen, { chosen = if (pick.key in chosen) chosen - pick.key else chosen + pick.key }) { open(pick, go) }
                        }
                    }
                }
            }
        }
        if (chosen.isNotEmpty()) {
            Line()
            Centered { PrimaryButton(if (chosen.size == 1) "이걸로 코스 짜기" else "${chosen.size}곳 이어서 코스 짜기", { go.editCourse(date = date, keys = chosen) }, Modifier.fillMaxWidth().padding(16.dp)) }
        }
    }
}

private const val SHOWN = 20

internal fun dayChip(date: String, today: String): String =
    if (Days.between(today, date) in 0..1) Say.day(date, today) else "${date.substring(5, 7).toInt()}/${date.takeLast(2).toInt()} ${Days.weekday(date)}"

/** 물음 하나와 옆으로 놓인 답. */
@Composable
internal fun <T> Ask(label: String, options: List<T>, selected: T, name: (T) -> String, onSelect: (T) -> Unit) = Row(verticalAlignment = Alignment.CenterVertically) {
    val style = MaterialTheme.typography.labelMedium
    Text(label, Modifier.padding(start = 20.dp).width(lineWidth("아빠 체력", style)), style = style, color = LocalInk.current.soft)
    Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { Choice(name(it), it == selected, { onSelect(it) }) }
    }
}

/** [chosen]이 null이면 표시 칸이 없다. */
@Composable
internal fun PickRow(pick: Pick, chosen: Boolean?, onChoose: () -> Unit = {}, onOpen: () -> Unit) = Row(
    Modifier.fillMaxWidth().clickable(onClickLabel = "자세히", onClick = onOpen).padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically,
) {
    val ink = LocalInk.current
    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(pick.name, style = MaterialTheme.typography.titleMedium)
        Text(facts(pick), style = MaterialTheme.typography.bodySmall, color = ink.soft)
        if (pick.why.isNotEmpty()) Text(pick.why.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
    }
    if (chosen == null) Icon(AppIcons.Forward, null, Modifier.padding(horizontal = 12.dp), tint = ink.soft)
    else Checkbox(
        chosen, { onChoose() }, Modifier.semantics { contentDescription = "${pick.name} 코스에 넣기" },
        colors = CheckboxDefaults.colors(checkedColor = ink.ink, uncheckedColor = ink.soft, checkmarkColor = ink.onInk),
    )
}

/** "실외 · 가는 데 20분 · 1시간 40분 · 1만 5천 원" */
internal fun facts(pick: Pick): String = listOfNotNull(
    if (pick.travel == 0) "집에서" else pick.inOut.label,
    if (pick.travel == 0) null else "가는 데 ${Say.length(pick.travel)}",
    Say.length(pick.stay),
    if (pick.cost == 0) null else Say.won(pick.cost),
).joinToString(" · ")
