package com.jeiel85.daddyweekend.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.jeiel85.daddyweekend.MainActivity
import com.jeiel85.daddyweekend.R
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.notification.Reminders
import com.jeiel85.daddyweekend.notification.withApp

/** 가장 가까운 코스 하나. */
class WeekendWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = withApp(context) {
        val now = System.currentTimeMillis()
        update(it, Weekend(it.repository.snapshot(), Days.ofMillis(now), Days.minuteOf(now)))
    }

    companion object {
        private const val CODE = 900_000

        fun update(context: Context, weekend: Weekend) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, WeekendWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context, weekend))
        }

        /** 위젯에 적을 제목과 그 아래 글. */
        fun text(weekend: Weekend): Pair<String, String> {
            val course = weekend.coming.firstOrNull() ?: return "정한 코스가 없어요" to "눌러서 갈 곳 고르기"
            val o = course.outing
            // 위젯은 분마다 새로 그리지 않으므로 나선 뒤에는 시각 대신 다음에 갈 곳만 적는다.
            if (o.started) return course.title to (course.current?.let { "다음: ${it.name}" } ?: "다녀온 기록을 남겨 주세요")
            return "${Say.day(o.date, weekend.today)} ${course.title}" to "${Say.clock(o.start)} 출발 · ${Say.clock(course.home())} 집 도착"
        }

        fun views(context: Context, weekend: Weekend): RemoteViews = RemoteViews(context.packageName, R.layout.widget_weekend).apply {
            val (title, note) = text(weekend)
            setTextViewText(R.id.widget_title, title)
            setTextViewText(R.id.widget_note, note)
            val course = weekend.coming.firstOrNull()
            setOnClickPendingIntent(
                R.id.widget_root,
                Reminders.open(context, CODE, if (course == null) MainActivity.ACTION_PICK else MainActivity.ACTION_COURSE, course?.outing?.id ?: 0),
            )
        }
    }
}
