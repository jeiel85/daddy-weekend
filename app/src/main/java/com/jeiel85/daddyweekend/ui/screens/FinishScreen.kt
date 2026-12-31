package com.jeiel85.daddyweekend.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.domain.Picks
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Choices
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.LARGE
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.LineField
import com.jeiel85.daddyweekend.ui.components.NumberField
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.SecondaryButton
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.Thumb
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

private const val SKIPPED = "안 감"

/** 다녀온 뒤 한 번 적는다. 다음에 고를 때 여기 적은 것을 본다. */
@Composable
fun FinishScreen(weekend: Weekend, actions: WeekendActions, go: Navigator, id: Long) {
    val course = weekend.course(id)
    if (course == null) { LaunchedEffect(Unit) { go.back() }; return }
    val o = course.outing
    var answers by rememberSaveable(stateSaver = listSaver<List<String>, String>({ it }, { it })) { mutableStateOf(course.stops.map { it.liked?.label.orEmpty() }) }
    var cost by rememberSaveable { mutableStateOf(o.cost.takeIf { it > 0 }?.toString().orEmpty()) }
    var memo by rememberSaveable { mutableStateOf(o.memo) }
    var photo by rememberSaveable { mutableStateOf(o.photo) }
    var saving by remember { mutableStateOf(false) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) actions.addPhoto(uri) { photo = it } }
    fun choosePhoto() { runCatching { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }.onFailure { actions.notify("사진을 고르는 앱이 없어요") } }
    val planned = remember(course) { course.stops.mapNotNull { weekend.pick(Picks.key(it))?.cost }.sum() }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("${Say.day(o.date, weekend.today)} 기록", go::back, close = true)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                SectionTitle("어땠어요?", trailing = "다음에 고를 때 참고해요")
                Group {
                    course.stops.forEachIndexed { i, stop ->
                        if (i > 0) Line()
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stop.name, style = MaterialTheme.typography.titleMedium)
                            Choices(Liked.entries.map { it.label } + SKIPPED, answers[i], { picked -> answers = answers.mapIndexed { j, a -> if (i != j) a else if (a == picked) "" else picked } })
                        }
                    }
                }
                SectionTitle("사진 한 장")
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (photo.isNotEmpty()) Thumb(photo, "고른 사진", Modifier.fillMaxWidth().aspectRatio(4f / 3).clip(RoundedCornerShape(12.dp)), LARGE)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SecondaryButton(if (photo.isEmpty()) "사진 고르기" else "다른 사진", ::choosePhoto, Modifier.weight(1f))
                        if (photo.isNotEmpty()) SecondaryButton("빼기", { photo = "" }, Modifier.weight(1f))
                    }
                }
                NumberField(cost, { cost = it }, "쓴 돈", "원", Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp), help = if (planned > 0) "짤 때는 ${Say.won(planned)}쯤으로 봤어요" else "")
                LineField(memo, { memo = it }, "메모", Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), placeholder = "예: 주차장이 11시면 차요", singleLine = false)
            }
        }
        Line()
        val went = answers.any { it != SKIPPED }
        Centered {
            PrimaryButton(
                if (went) "저장" else "간 곳이 하나는 있어야 해요",
                {
                    saving = true
                    val stops = course.stops.mapIndexedNotNull { i, stop -> if (answers[i] == SKIPPED) null else stop.copy(liked = Liked.entries.firstOrNull { it.label == answers[i] }) }
                    actions.save(course.copy(outing = o.copy(done = true, cost = cost.toIntOrNull() ?: 0, memo = memo.trim(), photo = photo), stops = stops), { actions.notify("'다녀온 날'에 남겼어요"); go.back() }, { saving = false })
                },
                Modifier.fillMaxWidth().padding(16.dp), enabled = went && !saving,
            )
        }
    }
}
