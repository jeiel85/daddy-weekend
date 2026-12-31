package com.jeiel85.daddyweekend.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.domain.BackupJson
import com.jeiel85.daddyweekend.domain.Checks
import com.jeiel85.daddyweekend.domain.Course
import com.jeiel85.daddyweekend.domain.DateInput
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Drafts
import com.jeiel85.daddyweekend.domain.Ideas
import com.jeiel85.daddyweekend.domain.Packs
import com.jeiel85.daddyweekend.domain.Pick
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Slot
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Card
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Choice
import com.jeiel85.daddyweekend.ui.components.DateField
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.LineField
import com.jeiel85.daddyweekend.ui.components.Minutes
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.SecondaryButton
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.TimeRow
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.components.Warnings
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

private val CourseSaver = Saver<Course, String>({ BackupJson.write(it) }, { BackupJson.course(it) })

/** 처음 채워 줄 코스. 지운 코스면 null. */
internal fun startingCourse(weekend: Weekend, id: Long, again: Long, date: String, keys: List<String>): Course? = when {
    id != 0L -> weekend.course(id)
    again != 0L -> weekend.course(again)?.let { Drafts.again(it, weekend) }
    else -> {
        val picks = keys.mapNotNull(weekend::pick)
        val course = picks.fold(Drafts.empty(date.ifEmpty { weekend.days.first { Days.dayOfWeek(it) == 6 || Days.dayOfWeek(it) == 0 } }, weekend), Drafts::add)
        if (picks.isEmpty()) course else course.copy(packs = Packs.of(course.outing.date, weekend.data.children, picks).map { Pack(text = it) })
    }
}

@Composable
fun CourseEditScreen(weekend: Weekend, actions: WeekendActions, go: Navigator, id: Long, again: Long = 0, date: String = "", keys: List<String> = emptyList()) {
    val initial = remember { startingCourse(weekend, id, again, date, keys) }
    if (initial == null) { LaunchedEffect(Unit) { go.back() }; return }
    var course by rememberSaveable(stateSaver = CourseSaver) { mutableStateOf(initial) }
    var packText by rememberSaveable { mutableStateOf(initial.packs.joinToString(", ") { it.text }) }
    var dateText by rememberSaveable { mutableStateOf(if (initial.outing.date.isEmpty() || initial.outing.date in weekend.days) "" else initial.outing.date) }
    var otherDay by rememberSaveable { mutableStateOf(dateText.isNotEmpty()) }
    var opened by rememberSaveable { mutableIntStateOf(-1) }
    var adding by rememberSaveable { mutableStateOf(initial.stops.isEmpty()) }
    var saving by remember { mutableStateOf(false) }
    val o = course.outing
    fun outing(change: (Outing) -> Outing) { course = course.copy(outing = change(course.outing)) }
    fun stops(change: MutableList<Stop>.() -> Unit) { course = course.copy(stops = course.stops.toMutableList().apply(change)) }

    if (adding) {
        AddStopScreen(weekend, { adding = false }) { pick ->
            course = Drafts.add(course, pick)
            val have = Packs.split(packText)
            packText = (have + Packs.of(o.date.ifEmpty { weekend.today }, weekend.data.children, listOf(pick))).distinct().joinToString(", ")
            adding = false
        }
        return
    }
    val dateOk = !otherDay || DateInput.parseAhead(dateText, weekend.today) != null
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(if (id == 0L) "코스 짜기" else "코스 고치기", go::back, close = true)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    weekend.days.forEach { day -> Choice(dayChip(day, weekend.today), !otherDay && o.date == day, { otherDay = false; outing { Drafts.move(it, day, weekend) } }) }
                    Choice("다른 날", otherDay, { otherDay = true; DateInput.parseAhead(dateText, weekend.today)?.let { day -> outing { Drafts.move(it, day, weekend) } } })
                    Choice("날은 나중에", !otherDay && o.date.isEmpty(), { otherDay = false; outing { it.copy(date = "") } })
                }
                if (otherDay) DateField(dateText, { typed -> dateText = typed; DateInput.parseAhead(typed, weekend.today)?.let { day -> outing { Drafts.move(it, day, weekend) } } }, weekend.today, Modifier.padding(horizontal = 16.dp), parse = DateInput::parseAhead)

                Group(Modifier.padding(top = 16.dp)) { TimeRow("집에서 출발", o.start) { v -> outing { it.copy(start = v) } } }

                SectionTitle("들를 곳", trailing = if (course.stops.isEmpty()) "" else "${Say.clock(course.home())} 집 도착")
                val slots = course.slots()
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slots.forEachIndexed { i, slot ->
                        StopEditor(
                            slot, i, opened == i, { opened = if (opened == i) -1 else i },
                            { change -> stops { this[i] = change(this[i]) } },
                            if (i == 0) null else ({ stops { add(i - 1, removeAt(i)) }; opened = i - 1 }),
                            if (i == slots.lastIndex) null else ({ stops { add(i + 1, removeAt(i)) }; opened = i + 1 }),
                            { stops { removeAt(i) }; opened = -1 },
                        )
                    }
                    SecondaryButton("들를 곳 더하기", { adding = true }, Modifier.fillMaxWidth(), AppIcons.Plus)
                    if (course.stops.isNotEmpty()) Card { Minutes("집에 오는 길", o.back, { v -> outing { it.copy(back = v) } }, Modifier.padding(start = 16.dp, end = 4.dp)) }
                }

                val warnings = remember(course, weekend.data) { Checks.of(course, weekend.data.places, weekend.data.children) }
                if (warnings.isNotEmpty()) {
                    Warnings(warnings, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
                    if (Checks.NO_LUNCH in warnings) SecondaryButton("점심 한 시간 넣기", { course = Drafts.withLunch(course) }, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp))
                }

                SectionTitle("챙길 것")
                LineField(packText, { packText = it }, "쉼표로 나눠 적기", Modifier.padding(horizontal = 16.dp), placeholder = "예: 물, 여벌 옷", singleLine = false)
                LineField(o.title, { v -> outing { it.copy(title = v) } }, "코스 이름", Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), help = "비워 두면 들를 곳 이름으로 보여요")
                LineField(o.memo, { v -> outing { it.copy(memo = v) } }, "메모", Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), singleLine = false)
            }
        }
        Line()
        Centered {
            PrimaryButton(
                if (o.date.isEmpty()) "담아 두기" else "저장",
                {
                    saving = true
                    val done = course.packs.filter { it.done }.map { it.text }.toSet()
                    val packs = Packs.split(packText).distinct().map { Pack(text = it, done = it in done) }
                    val cleaned = Drafts.postponed(initial, course.copy(outing = o.copy(title = o.title.trim(), memo = o.memo.trim()), packs = packs))
                    actions.save(cleaned, { saved -> if (id == 0L) go.saved(saved) else go.back() }, { saving = false })
                },
                Modifier.fillMaxWidth().padding(16.dp), enabled = !saving && course.stops.isNotEmpty() && dateOk,
            )
        }
    }
}

@Composable
private fun StopEditor(slot: Slot, index: Int, open: Boolean, onOpen: () -> Unit, change: ((Stop) -> Stop) -> Unit, up: (() -> Unit)?, down: (() -> Unit)?, remove: () -> Unit) = Card {
    val stop = slot.stop
    val ink = LocalInk.current
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "접기" else "고치기", onClick = onOpen).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).clip(CircleShape).background(ink.route), contentAlignment = Alignment.Center) { Text("${index + 1}", style = MaterialTheme.typography.titleSmall, color = ink.onRoute) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(stop.name, style = MaterialTheme.typography.titleMedium)
            Text("${Say.clock(slot.arrive + slot.wait)} – ${Say.clock(slot.leave)}", style = MaterialTheme.typography.bodyMedium, color = ink.soft)
        }
        Icon(if (open) AppIcons.Up else AppIcons.Down, null, tint = ink.soft)
    }
    if (open) {
        Line()
        Column(Modifier.padding(start = 16.dp, end = 4.dp)) {
            LineField(stop.name, { v -> change { it.copy(name = v.ifBlank { it.name }) } }, "이름", Modifier.padding(end = 12.dp))
            Minutes(if (index == 0) "집에서 가는 길" else "앞 곳에서 가는 길", stop.travel, { v -> change { it.copy(travel = v) } })
            Minutes("머무는 시간", stop.stay, { v -> change { it.copy(stay = v) } }, min = 5)
        }
        if (stop.fixed >= 0) TimeRow("예약 시각", stop.fixed) { v -> change { it.copy(fixed = v) } }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ change { it.copy(fixed = if (it.fixed >= 0) -1 else (slot.arrive + 9) / 10 * 10 % (24 * 60)) } }) { Text(if (stop.fixed >= 0) "예약 없애기" else "예약 시각 적기", color = ink.ink) }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                IconButton({ up?.invoke() }, enabled = up != null) { Icon(AppIcons.Up, "앞으로 옮기기") }
                IconButton({ down?.invoke() }, enabled = down != null) { Icon(AppIcons.Down, "뒤로 옮기기") }
                IconButton(remove) { Icon(AppIcons.Trash, "'${stop.name}' 빼기") }
            }
        }
    }
}

/** 모아 둔 곳과 할 거리에서 고르거나 이름만 적어 넣는다. */
@Composable
fun AddStopScreen(weekend: Weekend, onClose: () -> Unit, onAdd: (Pick) -> Unit) {
    BackHandler(onBack = onClose)
    var text by rememberSaveable { mutableStateOf("") }
    val typed = text.trim()
    val places = weekend.data.places.filter { typed in it.name || typed in it.address }
    val ideas = Ideas.all.filter { typed in it.name }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("들를 곳 더하기", onClose, close = true)
        Centered(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
                item { LineField(text, { text = it }, "이름", Modifier.padding(horizontal = 16.dp), placeholder = "찾거나 새로 적기") }
                if (typed.isNotEmpty() && places.none { it.name == typed }) item {
                    PrimaryButton("'$typed' 넣기", { onAdd(Pick.of(Place(name = typed, travel = 20, stay = 60))) }, Modifier.fillMaxWidth().padding(16.dp))
                }
                if (places.isNotEmpty()) {
                    item { SectionTitle("모아 둔 곳") }
                    item { Group { places.forEachIndexed { i, p -> if (i > 0) Line(); PickRow(Pick.of(p), null) { onAdd(Pick.of(p)) } } } }
                }
                if (ideas.isNotEmpty()) {
                    item { SectionTitle("할 거리") }
                    item { Group { ideas.forEachIndexed { i, idea -> if (i > 0) Line(); PickRow(Pick.of(idea), null) { onAdd(Pick.of(idea)) } } } }
                }
            }
        }
    }
}
