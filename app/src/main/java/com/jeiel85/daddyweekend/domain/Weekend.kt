package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.WeekendData

/** 화면이 그리는 지금. [now]는 자정에서 지난 분. */
class Weekend(val data: WeekendData, val today: String, val now: Int) {
    val courses: List<Course> = run {
        val stops = data.stops.groupBy { it.outingId }
        val packs = data.packs.groupBy { it.outingId }
        data.outings.map { o -> Course(o, stops[o.id].orEmpty().sortedBy { it.position }, packs[o.id].orEmpty().sortedBy { it.id }) }
    }

    fun course(id: Long): Course? = courses.firstOrNull { it.outing.id == id }

    /** 오늘이거나 다가오는 코스. 가까운 것부터. */
    val coming: List<Course> = courses.filter { !it.outing.done && it.outing.date >= today }.sortedBy { it.outing.date }

    /** 날이 지났는데 어땠는지 적지 않은 코스. */
    val unfinished: List<Course> = courses.filter { !it.outing.done && it.outing.date.isNotEmpty() && it.outing.date < today }.sortedByDescending { it.outing.date }

    /** 날을 정하지 않고 담아 둔 코스. */
    val kept: List<Course> = courses.filter { it.outing.date.isEmpty() }.sortedByDescending { it.outing.id }

    val past: List<Course> = courses.filter { it.outing.done }.sortedByDescending { it.outing.date }

    val visits: List<Picks.Visit> = Picks.visits(courses)

    /** 오늘 길을 나선 코스면 지금 시각에 맞춰 센다. */
    fun clock(course: Course): Int? = now.takeIf { course.outing.started && !course.outing.done && course.outing.date == today }

    fun picks(condition: Condition, turn: Int): List<Pick> = Picks(data.children, visits).rank(data.places.map(Pick::of) + Ideas.all.map(Pick::of), condition, turn)

    fun pick(key: String): Pick? = data.places.firstOrNull { "p${it.id}" == key }?.let(Pick::of) ?: Ideas.all.firstOrNull { it.key == key }?.let(Pick::of)

    fun visitsOf(key: String): List<Picks.Visit> = visits.filter { it.key == key }.sortedByDescending { it.date }

    /** 이번 주 토요일. 토요일과 일요일에는 그 주말의 토요일이다. */
    val saturday: String = Days.dayOfWeek(today).let { d -> Days.plus(today, if (d == 0) -1 else 6 - d) }

    /** 코스를 짤 만한 가까운 날. */
    val days: List<String> = (listOf(today, saturday, Days.plus(saturday, 1), Days.plus(saturday, 7), Days.plus(saturday, 8))).filter { it >= today }.distinct().sorted()

    val years: List<Int> = (past.map { it.outing.date.take(4).toInt() } + today.take(4).toInt()).distinct().sortedDescending()

    /** 그해의 주말마다 다녀온 코스. 토요일 날짜로 적고, 평일에 다녀온 것은 그 주에 넣는다. */
    fun year(year: Int): List<Pair<String, List<Course>>> {
        val first = "$year-01-01"
        var saturday = Days.plus(first, 6 - Days.dayOfWeek(first))
        val weeks = mutableListOf<Pair<String, List<Course>>>()
        while (saturday.startsWith("$year")) {
            val monday = Days.plus(saturday, -5)
            val sunday = Days.plus(saturday, 1)
            weeks += saturday to past.filter { it.outing.date in monday..sunday }
            saturday = Days.plus(saturday, 7)
        }
        return weeks
    }
}
