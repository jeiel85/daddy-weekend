package com.jeiel85.daddyweekend.notification

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.daddyweekend.R
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.ui.Samples
import com.jeiel85.daddyweekend.widget.WeekendWidget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "ko-rKR")
class RemindersTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val w = Samples.at()
    private val now = Samples.millis(Samples.TODAY, "20:10")
    private val eve = ReminderType.EVE.code(1)
    private val start = ReminderType.START.code(1)

    @Test
    fun plansTheEveAndTheMorning() {
        val plan = Reminders.plan(w, Settings(notifyFriday = true), now)
        assertEquals(Samples.millis("2027-05-14", "20:00"), plan[eve])
        assertEquals(Samples.millis(Samples.SATURDAY, "08:30"), plan[start])
        assertEquals(Samples.millis("2027-05-14", "20:00"), plan[ReminderType.FRIDAY.code()])
        assertEquals(Samples.millis("2027-05-14", "00:05"), plan[ReminderType.NEW_DAY.code()])
        assertEquals("금요일 저녁이 지나면 다음 금요일", Samples.millis("2027-05-21", "20:00"), Reminders.plan(Samples.at(today = "2027-05-14", clock = "21:00"), Settings(notifyFriday = true), Samples.millis("2027-05-14", "21:00"))[ReminderType.FRIDAY.code()])
        assertEquals(setOf(ReminderType.NEW_DAY.code()), Reminders.plan(w, Settings(notifyEve = false, notifyStart = false), now).keys)
        assertFalse("나선 뒤에는 알리지 않는다", start in Reminders.plan(Samples.at(Samples.outside), Settings(), now))
    }

    @Test
    fun saysWhatIsLeftToPack() {
        val friday = Samples.at(today = "2027-05-14", clock = "20:00")
        assertEquals(ReminderText("내일 오전 9:30에 나가요", "나무숲 과학관, 해오름 어린이 공원\n챙길 것: 물, 모자, 선크림"), Reminders.text(eve, friday, Settings()))
        val morning = Samples.at(today = Samples.SATURDAY, clock = "08:30")
        assertEquals("오전 9:30에 출발해요", Reminders.text(start, morning, Settings())?.title)
        assertNull("출발 시각이 지나 도착한 알람", Reminders.text(start, Samples.at(today = Samples.SATURDAY, clock = "09:31"), Settings()))
        assertNull("날을 옮긴 코스", Reminders.text(eve, w, Settings()))
        assertNull("지운 코스", Reminders.text(ReminderType.EVE.code(99), friday, Settings()))
        assertNull("주말에 정한 것이 있다", Reminders.text(ReminderType.FRIDAY.code(), friday, Settings(notifyFriday = true)))
        assertTrue(Reminders.text(ReminderType.FRIDAY.code(), Samples.at(WeekendData(), "2027-05-14", "20:00"), Settings(notifyFriday = true)) != null)
    }

    @Test
    fun rescheduleReplacesOldAlarms() {
        val alarms = shadowOf(context.getSystemService(AlarmManager::class.java))
        Reminders.sync(context, w, Settings(), now)
        val first = alarms.scheduledAlarms.size
        Reminders.sync(context, w, Settings(), now)
        assertEquals("두 번 맞춰도 늘지 않는다", first, alarms.scheduledAlarms.size)
        Reminders.sync(context, Samples.at(WeekendData()), Settings(), now)
        assertEquals("자정 알람 하나만, 두 겹으로", 2, alarms.scheduledAlarms.size)
    }

    @Test
    fun aDoubledAlarmRingsOnce() {
        Reminders.sync(context, w, Settings(), now)
        val at = Samples.millis("2027-05-14", "20:00")
        assertFalse("아직 때가 아니다", Reminders.take(context, eve, at - 1))
        // 울리는 사이 다른 일로 다시 맞춰도 막 지난 알람은 남는다.
        Reminders.sync(context, Samples.at(today = "2027-05-14", clock = "20:01"), Settings(), at + 60_000)
        assertTrue(Reminders.take(context, eve, at + 120_000))
        assertFalse(Reminders.take(context, eve, at + 130_000))
    }

    @Test
    fun noticeOpensTheCourse() {
        Reminders.show(context, start, ReminderText("제목", "글"))
        val shown = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications.single()
        val intent: Intent = shadowOf(shown.contentIntent).savedIntent
        assertEquals(com.jeiel85.daddyweekend.MainActivity.ACTION_COURSE to 1L, intent.action to intent.getLongExtra("id", 0))
    }

    @Test
    fun leavingClearsTheNotice() {
        val manager = context.getSystemService(NotificationManager::class.java)
        Reminders.show(context, start, ReminderText("제목", "글"))
        Reminders.sync(context, w, Settings(), now)
        assertEquals(1, shadowOf(manager).size())
        Reminders.sync(context, Samples.at(Samples.outside, Samples.SATURDAY, "09:42"), Settings(), Samples.millis(Samples.SATURDAY, "09:42"))
        assertEquals(0, shadowOf(manager).size())
    }

    @Test
    fun widgetShowsTheNearestCourse() {
        assertEquals("5월 15일 토요일 나무숲 과학관, 해오름 어린이 공원" to "오전 9:30 출발 · 오후 4:05 집 도착", WeekendWidget.text(w))
        assertEquals("다음: 버들 칼국수", WeekendWidget.text(Samples.at(Samples.outside, Samples.SATURDAY, "13:10")).second)
        assertEquals("정한 코스가 없어요", WeekendWidget.text(Samples.at(WeekendData())).first)
        val view = WeekendWidget.views(context, w).apply(context, FrameLayout(context))
        assertEquals("오전 9:30 출발 · 오후 4:05 집 도착", view.findViewById<TextView>(R.id.widget_note).text.toString())
    }
}
