package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind

/** 가기 전에 걸리는 것. */
object Checks {
    const val NO_LUNCH = "점심 먹을 자리가 없어요"
    private const val NOON = 12 * 60
    private const val LUNCH_END = 14 * 60
    private const val LATE_HOME = 20 * 60

    fun of(course: Course, places: List<Place>, children: List<Child>): List<String> = buildList {
        val date = course.outing.date
        val slots = course.slots()
        slots.forEach { slot ->
            val place = places.firstOrNull { it.id == slot.stop.placeId }
            val name = slot.stop.name
            if (place != null) {
                if (date.isNotEmpty() && Weekdays.has(place.closed, Days.dayOfWeek(date))) add("$name${Josa.topic(name)} ${Days.weekday(date)}요일에 쉬어요")
                val begin = slot.arrive + slot.wait
                if (place.open >= 0 && begin < place.open) add("$name${Josa.topic(name)} ${Say.clock(place.open)}에 열어요")
                if (place.close >= 0 && slot.leave > place.close) add("$name${Josa.topic(name)} ${Say.clock(place.close)}에 닫아요")
                if (place.booking && slot.stop.fixed < 0) add("$name${Josa.topic(name)} 예약해야 해요. 예약했으면 시각을 적어 주세요")
                if (date.isNotEmpty()) children.filterNot { Ages.fits(it, date, place.minAge, place.maxAge) }.takeIf { it.isNotEmpty() }
                    ?.let { add("$name${Josa.topic(name)} ${Ages.range(place.minAge, place.maxAge)}라 ${it.joinToString(", ") { c -> c.name }}에게 안 맞을 수 있어요") }
            }
            if (slot.late > 0) add("$name 예약에 ${Say.length(slot.late)} 늦어요")
        }
        if (slots.isNotEmpty()) {
            val home = course.home()
            val ate = course.stops.any { s -> s.meal || places.any { it.id == s.placeId && it.kind == PlaceKind.FOOD } }
            if (course.outing.start < NOON && home > LUNCH_END && !ate) add(NO_LUNCH)
            if (home > LATE_HOME) add("집에 ${Say.clock(home)}에 도착해요")
        }
    }.distinct()
}

/** 요일을 비트로 적는다. 일요일이 첫 비트다. */
object Weekdays {
    fun has(mask: Int, day: Int): Boolean = mask shr day and 1 == 1
    fun days(mask: Int): Set<Int> = (0..6).filter { has(mask, it) }.toSet()
    fun mask(days: Set<Int>): Int = days.sumOf { 1 shl it }
}

object Josa {
    private fun ends(word: String): Boolean = word.trim().lastOrNull()?.let { it in '가'..'힣' && (it - '가') % 28 != 0 } ?: false
    fun topic(word: String): String = if (ends(word)) "은" else "는"
    fun subject(word: String): String = if (ends(word)) "이" else "가"
    fun objective(word: String): String = if (ends(word)) "을" else "를"
}
