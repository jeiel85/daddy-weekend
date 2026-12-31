package com.jeiel85.daddyweekend.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.jeiel85.daddyweekend.BuildConfig
import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.data.ThemeMode
import com.jeiel85.daddyweekend.domain.Ages
import com.jeiel85.daddyweekend.domain.DateInput
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.AppIcons
import com.jeiel85.daddyweekend.ui.components.Centered
import com.jeiel85.daddyweekend.ui.components.Choice
import com.jeiel85.daddyweekend.ui.components.Confirm
import com.jeiel85.daddyweekend.ui.components.DateField
import com.jeiel85.daddyweekend.ui.components.Group
import com.jeiel85.daddyweekend.ui.components.Item
import com.jeiel85.daddyweekend.ui.components.Line
import com.jeiel85.daddyweekend.ui.components.LineField
import com.jeiel85.daddyweekend.ui.components.PrimaryButton
import com.jeiel85.daddyweekend.ui.components.SectionTitle
import com.jeiel85.daddyweekend.ui.components.Toggle
import com.jeiel85.daddyweekend.ui.components.TopBar
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.viewmodel.WeekendActions

@Composable
fun MoreScreen(weekend: Weekend, settings: Settings, actions: WeekendActions, go: Navigator, createBackup: () -> Unit, openBackup: () -> Unit) {
    val context = LocalContext.current
    var clearing by rememberSaveable { mutableStateOf(false) }
    val row = Modifier.padding(horizontal = 16.dp)
    val data = weekend.data
    Column(Modifier.fillMaxSize()) {
        TopBar("더보기")
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
                Group {
                    Item("아이", if (data.children.isEmpty()) "생일을 적으면 나이에 맞는 것만 골라 줘요" else data.children.joinToString(", ") { "${it.name} ${Ages.say(it.birth, weekend.today)}" }, onClick = go::children)
                }

                SectionTitle("알림")
                Group {
                    if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                        Item("휴대폰 설정에서 알림이 꺼져 있어요", "눌러서 켜기") {
                            runCatching { context.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) }.onFailure { actions.notify("설정을 열지 못했어요") }
                        }
                        Line()
                    }
                    Toggle("나가기 전날 저녁 8시쯤", "챙길 것을 알려요", settings.notifyEve, row) { v -> actions.updateSettings { it.copy(notifyEve = v) } }
                    Line()
                    Toggle("출발 한 시간 전쯤", "나갈 시각과 아직 못 챙긴 것을 알려요", settings.notifyStart, row) { v -> actions.updateSettings { it.copy(notifyStart = v) } }
                    Line()
                    Toggle("금요일 저녁 8시쯤", "주말에 정한 것이 없을 때만 알려요", settings.notifyFriday, row) { v -> actions.updateSettings { it.copy(notifyFriday = v) } }
                }

                SectionTitle("백업")
                Group {
                    Item("백업 파일 만들기", backupStatus(settings, data.isEmpty, weekend.today), onClick = createBackup)
                    Line()
                    Item("백업 파일로 되살리기", "새 휴대폰으로 옮길 때 써요", onClick = openBackup)
                }

                SectionTitle("화면")
                Group {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("밝기", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        listOf(ThemeMode.SYSTEM to "자동", ThemeMode.LIGHT to "밝게", ThemeMode.DARK to "어둡게").forEach { (mode, label) -> Choice(label, settings.theme == mode, { actions.updateSettings { it.copy(theme = mode) } }) }
                    }
                }

                SectionTitle("정보")
                Group {
                    Item("모두 지우기", "코스 ${data.outings.size}개, 갈 곳 ${data.places.size}곳") { clearing = true }
                    Line()
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("버전 ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "기록과 사진은 이 휴대폰에만 저장되고, 이 앱은 인터넷을 쓰지 않아요. 백업 파일은 암호가 걸려 있지 않으니 아무에게나 보내지 마세요.\n\n할 거리의 시간과 비용은 어림값이에요. 여는 날과 값은 가기 전에 확인하세요.\n\n글꼴: Pretendard (SIL Open Font License 1.1)",
                            style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft,
                        )
                    }
                }
            }
        }
    }
    if (clearing) Confirm(
        "모두 지울까요?", "코스 ${data.outings.size}개, 갈 곳 ${data.places.size}곳, 사진 ${data.photos.size}장과 아이 생일이 이 휴대폰에서 사라지고 되돌릴 수 없어요. 따로 저장한 백업 파일은 그대로 남아요.",
        "모두 지우기", actions::clearAll, { clearing = false },
    )
}

private fun backupStatus(settings: Settings, empty: Boolean, today: String): String = when {
    settings.lastBackupAt == 0L -> "사진까지 파일 하나에 담아요. 구글 드라이브에 두면 휴대폰을 잃어버려도 남아요"
    else -> "마지막 백업 ${Say.day(Days.ofMillis(settings.lastBackupAt), today)}" + if (settings.needsBackup && !empty) ", 그 뒤에 바뀐 것이 있어요" else ""
}

@Composable
fun ChildrenScreen(weekend: Weekend, actions: WeekendActions, go: Navigator) {
    var name by rememberSaveable { mutableStateOf("") }
    var birth by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val date = DateInput.parseLoose(birth, weekend.today)
    val wrong = when {
        date == null -> birth.isNotEmpty()
        else -> date > weekend.today || Ages.at(date, weekend.today) > 19
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar("아이", go::back)
        Centered(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                if (weekend.data.children.isNotEmpty()) Group {
                    weekend.data.children.forEachIndexed { i, child ->
                        if (i > 0) Line()
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${child.name}, ${Ages.say(child.birth, weekend.today)}", style = MaterialTheme.typography.titleMedium)
                                Text(Days.long(child.birth), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.soft)
                            }
                            IconButton({ actions.delete(child) }) { Icon(AppIcons.Trash, "${child.name} 지우기") }
                        }
                    }
                }
                SectionTitle(if (weekend.data.children.isEmpty()) "이름과 생일을 적어 주세요" else "아이 더하기")
                LineField(name, { name = it }, "이름", Modifier.padding(horizontal = 16.dp), error = if (tried && name.isBlank()) "이름을 적어 주세요" else "")
                DateField(birth, { birth = it }, weekend.today, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), "생일", showError = tried)
                if (wrong && date != null) Text("열아홉 살까지의 생일을 적어 주세요", Modifier.padding(horizontal = 32.dp), style = MaterialTheme.typography.bodySmall, color = LocalInk.current.over)
                PrimaryButton(
                    "더하기",
                    {
                        tried = true
                        if (name.isNotBlank() && date != null && !wrong) actions.save(Child(name = name.trim(), birth = date)) { name = ""; birth = ""; tried = false }
                    },
                    Modifier.fillMaxWidth().padding(16.dp),
                )
            }
        }
    }
}
