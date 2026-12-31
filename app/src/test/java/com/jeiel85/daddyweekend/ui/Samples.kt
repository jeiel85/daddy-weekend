package com.jeiel85.daddyweekend.ui

import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.data.Where
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Weekend

/** 시험과 스토어 그림에 쓰는 지어낸 한 집. 2027년 5월 13일은 목요일이다. */
object Samples {
    const val TODAY = "2027-05-13"
    const val SATURDAY = "2027-05-15"
    val children = listOf(Child(1, "서준", "2018-09-02"), Child(2, "하은", "2022-03-20"))
    val places = listOf(
        Place(1, "나무숲 과학관", address = "경기 과천시 상하벌로 1", inOut = Where.IN, travel = 45, stay = 150, cost = 12000, minAge = 4, closed = 2, open = 570, close = 1050, memo = "2층 물놀이 체험은 11시 전에 줄을 서요."),
        Place(2, "버들 칼국수", PlaceKind.FOOD, address = "경기 과천시 별양로 2", travel = 40, stay = 60, cost = 38000, effort = 1, closed = 1),
        Place(3, "해오름 어린이 공원", address = "경기 안양시 만안로 3", inOut = Where.OUT, travel = 20, stay = 90, maxAge = 10),
        Place(4, "솔방울 숲 놀이터", address = "경기 의왕시 숲길 4", inOut = Where.OUT, travel = 35, stay = 120, effort = 3, minAge = 4, pack = "여벌 양말, 물"),
        Place(5, "푸른 수영장", address = "경기 군포시 산본로 5", travel = 25, stay = 120, cost = 24000, effort = 3, minAge = 5, booking = true, pack = "수영복, 수영 모자, 물안경"),
    )
    private fun stop(id: Long, outing: Long, position: Int, place: Int, travel: Int, liked: Liked? = null, left: Int = -1) =
        places[place - 1].let { Stop(id, outing, position, it.name, it.id, "", travel, it.stay, -1, left, it.kind == PlaceKind.FOOD, "", liked) }

    private val coming = listOf(stop(1, 1, 0, 1, 45), stop(2, 1, 1, 2, 10), stop(3, 1, 2, 3, 20))
    val packs = listOf("물티슈", "여벌 옷", "물", "모자", "선크림").mapIndexed { i, t -> Pack(i + 1L, 1, t, i < 2) }

    private val pastDates = listOf("2027-01-09", "2027-01-23", "2027-02-07", "2027-02-20", "2027-03-06", "2027-03-14", "2027-04-03", "2027-04-10", "2027-04-25", "2027-05-01", "2027-05-05")
    private val past = pastDates.mapIndexed { i, date -> Outing(10L + i, date, done = true, started = true, cost = listOf(0, 42000, 24000)[i % 3], back = 30, memo = if (i == 10) "주차장이 11시에 다 찼어요" else "", photo = if (i == 10) "park.jpg" else if (i == 8) "zoo.jpg" else "") }
    private val pastStops = pastDates.indices.map { i -> stop(100L + i, 10L + i, 0, listOf(5, 1, 3)[i % 3], 25, listOf(Liked.AGAIN, Liked.FINE, Liked.AGAIN, Liked.NO)[i % 4]) }

    val data = WeekendData(
        children, places,
        listOf(Outing(1, SATURDAY, start = 9 * 60 + 30, back = 20), Outing(2, "2027-05-23", start = 13 * 60, back = 35), Outing(3, "", "비 오는 날 코스", back = 25)) + past,
        coming + Stop(4, 2, 0, "솔방울 숲 놀이터", 4, travel = 35, stay = 120) + listOf(Stop(5, 3, 0, "동네 도서관", idea = "library", travel = 15, stay = 90), Stop(6, 3, 1, "핫케이크 굽기", idea = "pancake", travel = 15, stay = 50)) + pastStops,
        packs,
    )

    /** 토요일에 길을 나서 첫 곳을 끝낸 뒤. */
    val outside = data.copy(
        outings = data.outings.map { if (it.id == 1L) it.copy(started = true, start = 9 * 60 + 42) else it },
        stops = data.stops.map { if (it.id == 1L) it.copy(left = 13 * 60 + 5) else it },
    )

    fun at(data: WeekendData = this.data, today: String = TODAY, clock: String = "20:10") = clock.split(":").map { it.toInt() }.let { (h, m) -> Weekend(data, today, h * 60 + m) }
    fun millis(date: String, clock: String) = clock.split(":").map { it.toInt() }.let { (h, m) -> Days.at(date, h * 60 + m) }
}
