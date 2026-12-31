package com.jeiel85.daddyweekend.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.domain.Checks
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Card
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.LARGE
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.RouteView
import com.jeiel85.daddyweekend.ui.components.SecondaryButton
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.Thumb
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.components.Warnings
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

@Composable
fun CourseScreen(weekend: Weekend, actions: WeekendActions, go: Navigator, id: Long) {
    val course = weekend.course(id)
    if (course == null) { LaunchedEffect(Unit) { go.back() }; return }
    val context = LocalContext.current
    val o = course.outing
    val today = o.date == weekend.today && !o.done
    val now = weekend.clock(course)
    val row = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)
    Column(Modifier.fillMaxSize()) {
        TopBar("", go::back) {
            if (!o.done) IconButton({ if (!Outside.share(context, course.message())) actions.notify("보낼 앱이 없어요") }) { Icon(AppIcons.Send, "식구에게 보내기") }
            IconButton({ if (o.done) go.finish(id) else go.editCourse(id) }) { Icon(AppIcons.Edit, "고치기") }
            IconButton({ actions.delete(course) }) { Icon(AppIcons.Trash, "지우기") }
        }
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (o.date.isEmpty()) "담아 둔 코스" else dayTitle(o.date, weekend.today), style = MaterialTheme.typography.bodyLarge, color = LocalInk.current.soft)
                    Text(course.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
                }
                if (o.photo.isNotEmpty()) Thumb(o.photo, "그날 사진", Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).aspectRatio(4f / 3).clip(RoundedCornerShape(12.dp)), LARGE)
                if (o.done) Text(if (o.cost > 0) "쓴 돈 ${Say.won(o.cost)}" else "쓴 돈은 적지 않았어요", Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodyLarge)
                if (o.memo.isNotEmpty()) Text(o.memo, Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyLarge)
                if (!o.done) Warnings(remember(course, weekend.data) { if (o.started) emptyList() else Checks.of(course, weekend.data.places, weekend.data.children) }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

                Card(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Box(Modifier.padding(vertical = 12.dp)) {
                        RouteView(course, now) { stop ->
                            val place = weekend.data.places.firstOrNull { it.id == stop.placeId }
                            if (stop.note.isNotEmpty() && !o.done) Text(stop.note, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium)
                            if (place != null && !o.done) TextButton({ if (!Outside.map(context, place.name, place.address, place.link)) actions.notify("지도를 열 앱이 없어요") }, contentPadding = PaddingValues(0.dp)) {
                                Icon(AppIcons.Pin, null, Modifier.padding(end = 4.dp).size(18.dp), tint = LocalInk.current.ink)
                                Text("지도", style = MaterialTheme.typography.titleSmall, color = LocalInk.current.ink)
                            }
                        }
                    }
                }

                if (course.packs.isNotEmpty() && !o.done) {
                    SectionTitle("챙길 것", trailing = "${course.packed}/${course.packs.size}")
                    Group { course.packs.forEachIndexed { i, pack -> if (i > 0) Line(); PackRow(pack) { actions.check(pack, it) } } }
                }
                when {
                    o.done -> PrimaryButton("이 코스 다시 쓰기", { go.editCourse(again = id) }, row)
                    o.date.isEmpty() -> PrimaryButton("날 정하기", { go.editCourse(again = id) }, row)
                    today && !o.started -> SecondaryButton("다녀온 기록 남기기", { go.finish(id) }, row)
                    o.date < weekend.today -> PrimaryButton("다녀온 기록 남기기", { go.finish(id) }, row)
                }
            }
        }
        if (today) {
            Line()
            Centered { DayButton(course, actions, go, Modifier.fillMaxWidth().padding(16.dp)) }
        }
    }
}

@Composable
private fun PackRow(pack: Pack, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().toggleable(pack.done, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
) {
    val ink = LocalInk.current
    Text(pack.text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = if (pack.done) ink.soft else ink.ink)
    Checkbox(pack.done, null, colors = CheckboxDefaults.colors(checkedColor = ink.ink, uncheckedColor = ink.soft, checkmarkColor = ink.onInk))
}
