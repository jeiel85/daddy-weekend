package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Stop

/** 한 곳에 머무는 때. [wait]는 예약 시각까지 기다리는 시간, [late]는 예약에 늦는 시간(분). */
data class Slot(val stop: Stop, val arrive: Int, val leave: Int, val wait: Int, val late: Int)

/** 코스 하나와 거기 딸린 것. */
data class Course(val outing: Outing, val stops: List<Stop>, val packs: List<Pack> = emptyList()) {
    val title: String get() = outing.title.ifBlank { stops.filterNot { it.meal }.ifEmpty { stops }.joinToString(", ") { it.name }.ifEmpty { "빈 코스" } }

    /**
     * 출발부터 차례로 센 시간표. [now]를 주면 지금 있는 곳에서 이미 지난 만큼 뒤를 함께 민다.
     * 자정을 넘기면 24시가 넘는 분으로 센다.
     */
    fun slots(now: Int? = null): List<Slot> {
        var clock = outing.start
        var here = true
        return stops.map { stop ->
            val arrive = clock + stop.travel
            val begin = maxOf(arrive, stop.fixed)
            val planned = begin + stop.stay
            val leave = when {
                stop.left >= 0 -> maxOf(stop.left, outing.start)
                now != null && outing.started && here -> { here = false; maxOf(planned, now) }
                else -> planned
            }
            clock = leave
            // 이미 끝낸 곳은 예상보다 일찍 닿았을 수 있다.
            if (stop.left >= 0) Slot(stop, minOf(arrive, leave), leave, 0, 0)
            else Slot(stop, arrive, leave, (begin - arrive).coerceAtLeast(0), if (stop.fixed < 0) 0 else (arrive - stop.fixed).coerceAtLeast(0))
        }
    }

    fun home(now: Int? = null): Int = (slots(now).lastOrNull()?.leave ?: outing.start) + if (stops.isEmpty()) 0 else outing.back

    /** 다음에 끝낼 곳. 모두 끝냈으면 null. */
    val current: Stop? get() = stops.firstOrNull { it.left < 0 }

    val packed: Int get() = packs.count { it.done }

    /** 식구에게 보낼 글. */
    fun message(): String = buildString {
        if (outing.date.isNotEmpty()) append(Days.monthDay(outing.date)).append(" ").append(Days.weekday(outing.date)).append("요일 ")
        append("코스\n").append(Say.clock(outing.start)).append(" 집에서 출발")
        slots().forEach { append("\n").append(Say.clock(maxOf(it.arrive, it.stop.fixed))).append(" ").append(it.stop.name).append(" (").append(Say.length(it.stop.stay)).append(")") }
        if (stops.isNotEmpty()) append("\n").append(Say.clock(home())).append(" 집 도착")
        if (packs.isNotEmpty()) append("\n\n챙길 것: ").append(packs.joinToString(", ") { it.text })
    }
}
