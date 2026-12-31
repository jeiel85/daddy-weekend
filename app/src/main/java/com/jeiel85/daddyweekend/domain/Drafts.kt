package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Stop
import kotlin.math.abs

/** 코스를 새로 짤 때 처음 채워 주는 값. 모두 화면에서 고칠 수 있다. */
object Drafts {
    private const val MORNING = 10 * 60
    private const val NOON = 12 * 60
    /** 이어서 가는 두 곳은 가까이 있다고 본다. */
    private const val HOP = 20

    fun empty(date: String, weekend: Weekend) = Course(Outing(date = date, start = if (date == weekend.today) soon(weekend.now) else MORNING, back = 0), emptyList())

    /** 오늘 나간다면 준비할 틈을 두고 10분 단위로. */
    private fun soon(now: Int): Int = if (now + 20 <= MORNING) MORNING else ((now + 29) / 10 * 10).coerceAtMost(23 * 60 + 50)

    /** 날을 바꾼다. 오늘로 옮기는데 나갈 시각이 이미 지났으면 지금 뒤로 민다. */
    fun move(outing: Outing, date: String, weekend: Weekend): Outing =
        outing.copy(date = date, start = if (date == weekend.today && !outing.started && outing.start < weekend.now) soon(weekend.now) else outing.start)

    /** 나선 뒤에 다른 날로 미루면 나선 표시와 끝낸 시각을 거둔다. */
    fun postponed(before: Course, after: Course): Course =
        if (!before.outing.started || before.outing.date == after.outing.date) after
        else after.copy(outing = after.outing.copy(started = false), stops = after.stops.map { it.copy(left = -1) })

    /** 끝에 한 곳을 더한다. 집에서 하는 것은 이동 시간이 없다. */
    fun add(course: Course, pick: Pick): Course {
        val before = course.stops.lastOrNull()
        val travel = when {
            before == null -> pick.travel
            pick.travel == 0 -> course.outing.back
            course.outing.back == 0 -> pick.travel
            else -> minOf(pick.travel, HOP)
        }
        return course.copy(outing = course.outing.copy(back = pick.travel), stops = course.stops + pick.stop().copy(travel = travel))
    }

    /** 지난 코스를 다시 쓴다. 기록은 두고 들를 곳과 챙길 것만 가져온다. */
    fun again(course: Course, weekend: Weekend): Course = Course(
        Outing(date = weekend.days.first { Days.dayOfWeek(it) == 6 || Days.dayOfWeek(it) == 0 }, title = course.outing.title, start = if (course.outing.started) MORNING else course.outing.start, back = course.outing.back),
        course.stops.map { it.copy(id = 0, outingId = 0, left = -1, liked = null, fixed = -1) },
        course.packs.map { Pack(text = it.text) },
    )

    /** 정오에 가장 가까운 틈에 점심을 넣는다. */
    fun withLunch(course: Course): Course {
        val gaps = listOf(course.outing.start) + course.slots().map { it.leave }
        val at = gaps.indices.minBy { abs(gaps[it] - NOON) }
        return course.copy(stops = course.stops.toMutableList().apply { add(at, Stop(name = "점심", travel = 10, stay = 60, meal = true)) })
    }
}
