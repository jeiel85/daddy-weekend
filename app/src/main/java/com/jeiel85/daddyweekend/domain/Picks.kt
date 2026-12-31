package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.data.Where

enum class Weather(val label: String) { CLEAR("좋아요"), RAIN("비·눈"), HOT("더워요"), COLD("추워요"), DUST("먼지") }

/** 쓸 수 있는 시간. */
enum class Room(val label: String, val minutes: Int) { SHORT("2시간", 120), HALF("반나절", 270), DAY("하루", 540) }

enum class Energy(val label: String, val level: Int) { LOW("쉬고 싶어요", 1), MID("보통", 2), HIGH("넉넉해요", 3) }

data class Condition(val date: String, val weather: Weather = Weather.CLEAR, val room: Room = Room.HALF, val energy: Energy = Energy.MID)

/** 고를 거리 하나. 모아 둔 곳이거나 준비된 할 거리다. */
data class Pick(
    val key: String, val name: String, val place: Place?, val idea: Idea?,
    val inOut: Where, val travel: Int, val stay: Int, val cost: Int, val effort: Int, val minAge: Int, val maxAge: Int,
    /** 고른 까닭. 앞의 것일수록 중요하다. */
    val why: List<String> = emptyList(),
) {
    val total: Int get() = travel * 2 + stay

    fun stop(): Stop = Stop(name = name, placeId = place?.id ?: 0, idea = idea?.key.orEmpty(), travel = travel, stay = stay, meal = place?.kind == PlaceKind.FOOD, note = idea?.how.orEmpty())

    companion object {
        fun of(p: Place) = Pick("p${p.id}", p.name, p, null, p.inOut, p.travel, p.stay, p.cost, p.effort, p.minAge, p.maxAge)
        fun of(i: Idea) = Pick(i.key, i.name, null, i, i.inOut, i.travel, i.stay, i.cost, i.effort, i.minAge, i.maxAge)
    }
}

/** 오늘 조건에 맞는 것을 고른다. 안 되는 것은 빼고, 되는 것은 점수를 매겨 줄 세운다. */
class Picks(private val children: List<Child>, private val visits: List<Visit>) {
    /** 언젠가 다녀온 곳 한 번. */
    data class Visit(val date: String, val key: String, val liked: Liked?)

    fun rank(all: List<Pick>, c: Condition, turn: Int = 0): List<Pick> = all.mapNotNull { score(it, c, turn) }.sortedByDescending { it.second }.map { it.first }

    private fun score(pick: Pick, c: Condition, turn: Int): Pair<Pick, Int>? {
        val outside = pick.inOut == Where.OUT
        if (outside && (c.weather == Weather.RAIN || c.weather == Weather.DUST)) return null
        if (pick.total > c.room.minutes + SLACK || pick.effort > c.energy.level) return null
        if (pick.place?.kind == PlaceKind.FOOD) return null
        if (pick.place != null && Weekdays.has(pick.place.closed, Days.dayOfWeek(c.date))) return null
        val month = c.date.substring(5, 7).toInt()
        if (pick.idea != null && pick.idea.months.isNotEmpty() && month !in pick.idea.months) return null
        val fit = children.count { Ages.fits(it, c.date, pick.minAge, pick.maxAge) }
        if (children.isNotEmpty() && fit == 0) return null

        var points = 0
        val why = mutableListOf<String>()
        if (children.size > 1) {
            if (fit == children.size) points += 3
            else why += children.filter { Ages.fits(it, c.date, pick.minAge, pick.maxAge) }.joinToString(", ") { it.name } + "에게 맞아요"
        }
        if (outside && (c.weather == Weather.HOT || c.weather == Weather.COLD)) { points -= 5; why += if (c.weather == Weather.HOT) "밖이라 더울 수 있어요" else "밖이라 추울 수 있어요" }
        if (!outside && c.weather != Weather.CLEAR) points += 2
        if (outside && c.weather == Weather.CLEAR && month in MILD) points += 2
        // 남는 시간이 너무 많은 것보다 시간을 알맞게 쓰는 것을 앞에 둔다.
        points += 3 * pick.total / c.room.minutes

        if (pick.place != null) points += 3
        val mine = visits.filter { it.key == pick.key && it.date <= c.date }
        val last = mine.maxByOrNull { it.date }
        if (last != null) {
            val days = Days.between(last.date, c.date)
            points += when { days < 21 -> -6; days < 60 -> -2; else -> 0 }
            why += ago(days) + " 다녀왔어요"
            when (last.liked) { Liked.AGAIN -> { points += 3; why.add(0, "또 가고 싶다고 했어요") }; Liked.NO -> points -= 8; else -> Unit }
        } else if (pick.place != null) { points += 3; why += "아직 안 가 봤어요" }
        if (pick.place?.booking == true) why += "예약해야 해요"
        // 점수가 같은 것은 날마다, 그리고 '다른 것 보기'를 누를 때마다 차례를 바꾼다.
        points = points * 8 + Math.floorMod((pick.key + c.date + turn).hashCode(), if (turn == 0) 16 else 40)
        return pick.copy(why = why) to points
    }

    companion object {
        /** 몇 분 넘는 것은 갈 만하다. */
        private const val SLACK = 20
        private val MILD = setOf(4, 5, 6, 9, 10)

        fun visits(data: List<Course>): List<Visit> = data.filter { it.outing.done && it.outing.date.isNotEmpty() }.flatMap { c -> c.stops.map { Visit(c.outing.date, key(it), it.liked) } }

        fun key(stop: Stop): String = if (stop.placeId > 0) "p${stop.placeId}" else stop.idea

        fun ago(days: Int): String = when { days <= 0 -> "오늘"; days == 1 -> "어제"; days < 14 -> "${days}일 전에"; days < 60 -> "${days / 7}주 전에"; days < 365 -> "${days / 30}달 전에"; else -> "${days / 365}년 전에" }
    }
}
