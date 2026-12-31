package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.data.Where
import com.jeiel85.daddyweekend.ui.Samples
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseTest {
    private val science = Samples.places[0]
    private fun course(vararg stops: Stop, start: Int = 600, back: Int = 30, date: String = Samples.SATURDAY, started: Boolean = false) =
        Course(Outing(date = date, start = start, back = back, started = started), stops.toList())

    @Test
    fun countsTheDayInOrder() {
        val c = course(Stop(name = "가", travel = 40, stay = 90), Stop(name = "나", travel = 10, stay = 60))
        assertEquals(listOf(640 to 730, 740 to 800), c.slots().map { it.arrive to it.leave })
        assertEquals(830, c.home())
        assertEquals("빈 코스가 집에 닿는 시각은 나선 시각", 600, course().home())
    }

    @Test
    fun waitsForABookingAndSaysWhenLate() {
        val early = course(Stop(name = "가", travel = 30, stay = 60, fixed = 660)).slots().single()
        assertEquals(listOf(630, 720, 30, 0), listOf(early.arrive, early.leave, early.wait, early.late))
        val late = course(Stop(name = "가", travel = 80, stay = 60, fixed = 660)).slots().single()
        assertEquals(listOf(680, 740, 0, 20), listOf(late.arrive, late.leave, late.wait, late.late))
    }

    @Test
    fun recountsFromNowOnTheDay() {
        val stops = arrayOf(Stop(name = "가", travel = 30, stay = 60, left = 720), Stop(name = "나", travel = 10, stay = 60), Stop(name = "다", travel = 20, stay = 30))
        val c = course(*stops, started = true)
        assertEquals("끝낸 시각부터 센다", listOf(720, 790, 840), c.slots(730).map { it.leave })
        assertEquals("머물 시간을 넘기면 지금부터 민다", listOf(720, 830, 880), c.slots(830).map { it.leave })
        assertEquals("나", c.current?.name)
        // 나서기 전에는 지금 시각이 시간표를 밀지 않는다.
        assertEquals(690, course(stops[0].copy(left = -1)).slots(900).single().leave)
    }

    @Test
    fun aStopFinishedEarlyDoesNotArriveAfterItEnds() {
        val slot = course(Stop(name = "가", travel = 60, stay = 60, left = 630), started = true).slots(640).single()
        assertEquals(630 to 630, slot.arrive to slot.leave)
    }

    @Test
    fun warnsBeforeGoing() {
        fun warn(c: Course) = Checks.of(c, Samples.places, Samples.children)
        val monday = course(Pick.of(science).stop(), date = "2027-05-17", start = 540)
        assertTrue("나무숲 과학관은 월요일에 쉬어요" in warn(monday))
        assertTrue("닫는 시각을 넘기면 알린다", warn(course(Pick.of(science).stop(), start = 900)).any { "오후 5:30에 닫아요" in it })
        assertTrue(warn(course(Pick.of(science).stop(), start = 500)).any { "오전 9:30에 열어요" in it })
        assertTrue(Checks.NO_LUNCH in warn(course(Pick.of(science).stop(), start = 660)))
        assertFalse("먹을 곳이 있으면 점심을 묻지 않는다", Checks.NO_LUNCH in warn(course(Pick.of(science).stop(), Pick.of(Samples.places[1]).stop(), start = 660)))
        assertTrue(warn(course(Stop(name = "가", stay = 600), start = 660)).any { it == "집에 오후 9:30에 도착해요" })
        val pool = course(Pick.of(Samples.places[4]).stop(), start = 780)
        assertTrue(warn(pool).any { "예약해야 해요" in it })
        assertFalse(warn(pool.copy(stops = pool.stops.map { it.copy(fixed = 840) })).any { "예약해야" in it })
        // 하은이는 다섯 살, 수영장은 다섯 살부터.
        assertFalse(warn(pool).any { "안 맞을" in it })
        assertTrue(Checks.of(pool, Samples.places, Samples.children.map { it.copy(birth = "2024-01-01") }).any { "안 맞을 수 있어요" in it })
    }

    @Test
    fun lunchGoesWhereNoonIs() {
        val c = Drafts.withLunch(course(Stop(name = "가", travel = 30, stay = 90), Stop(name = "나", travel = 10, stay = 120)))
        assertEquals(listOf("가", "점심", "나"), c.stops.map { it.name })
        assertFalse(Checks.NO_LUNCH in Checks.of(c, emptyList(), emptyList()))
    }

    @Test
    fun draftsFillTravel() {
        val w = Samples.at()
        val picks = listOf("p1", "p3", "pancake").map { w.pick(it)!! }
        val c = picks.fold(Drafts.empty(Samples.SATURDAY, w), Drafts::add)
        assertEquals("집에서, 가까운 다음 곳으로, 집으로", listOf(45, 20, 20), c.stops.map { it.travel })
        assertEquals("집에서 끝나면 오는 길이 없다", 0, c.outing.back)
        assertEquals("집에서 놀다가 나가면 그곳까지의 길", 45, listOf("pancake", "p1").map { w.pick(it)!! }.fold(Drafts.empty("", w), Drafts::add).stops[1].travel)
        assertEquals("오늘 나가면 지금보다 뒤", 14 * 60 + 40, Drafts.empty(Samples.TODAY, Samples.at(clock = "14:12")).outing.start)
        val afternoon = Samples.at(clock = "14:12")
        val saturday = Drafts.empty(Samples.SATURDAY, afternoon).outing
        assertEquals("오늘로 옮기면 지난 시각에 두지 않는다", 14 * 60 + 40, Drafts.move(saturday, Samples.TODAY, afternoon).start)
        assertEquals(10 * 60, Drafts.move(saturday, "2027-05-16", afternoon).start)
        assertEquals(10 * 60, Drafts.empty(Samples.TODAY, Samples.at(clock = "07:00")).outing.start)
    }

    @Test
    fun usingACourseAgainLeavesTheRecord() {
        val w = Samples.at(Samples.outside)
        val again = Drafts.again(w.course(1)!!, w)
        assertEquals(0L, again.outing.id)
        assertEquals(Samples.SATURDAY, again.outing.date)
        assertTrue(again.stops.all { it.id == 0L && it.left == -1 && it.liked == null })
        assertTrue(again.packs.none { it.done })
        assertEquals(3, again.stops.size)
    }

    @Test
    fun postponingADayAlreadyBegunStartsOver() {
        val begun = Samples.at(Samples.outside).course(1)!!
        val moved = Drafts.postponed(begun, begun.copy(outing = begun.outing.copy(date = "2027-05-16")))
        assertFalse(moved.outing.started)
        assertTrue(moved.stops.all { it.left == -1 })
        assertEquals("같은 날에 고치면 그대로", begun, Drafts.postponed(begun, begun))
    }

    @Test
    fun messageReadsLikeATimetable() = assertEquals(
        "5월 15일 토요일 코스\n오전 9:30 집에서 출발\n오전 10:15 나무숲 과학관 (2시간 30분)\n오후 12:55 버들 칼국수 (1시간)\n오후 2:15 해오름 어린이 공원 (1시간 30분)\n오후 4:05 집 도착\n\n챙길 것: 물티슈, 여벌 옷, 물, 모자, 선크림",
        Samples.at().course(1)!!.message(),
    )

    @Test
    fun picksWhatFitsTheDay() {
        val w = Samples.at()
        val sat = Condition(Samples.SATURDAY)
        fun keys(c: Condition) = w.picks(c, 0).map { it.key }
        assertTrue("비 오면 밖은 뺀다", w.picks(sat.copy(weather = Weather.RAIN), 0).none { it.inOut == Where.OUT })
        assertTrue("먹을 곳은 할 일로 고르지 않는다", "p2" !in keys(sat))
        assertTrue(w.picks(sat.copy(room = Room.SHORT), 0).all { it.total <= 140 })
        assertTrue(w.picks(sat.copy(energy = Energy.LOW), 0).all { it.effort == 1 })
        assertTrue("쉬는 날은 뺀다", "p1" !in keys(Condition("2027-05-17", room = Room.DAY)))
        assertTrue("계곡은 여름에만", "valley" !in keys(sat.copy(room = Room.DAY, energy = Energy.HIGH)))
        assertTrue("valley" in Samples.at(today = "2027-07-20").picks(Condition("2027-07-24", room = Room.DAY, energy = Energy.HIGH), 0).map { it.key })
        assertEquals("같은 날 같은 물음에는 같은 답", keys(sat), keys(sat))
        assertTrue("순서를 바꿔도 같은 것들", keys(sat).toSet() == w.picks(sat, 1).map { it.key }.toSet())
    }

    @Test
    fun picksRememberWhatTheyLiked() {
        val place = { id: Long -> Place(id, "곳$id", travel = 20, stay = 90) }
        fun rank(vararg visits: Picks.Visit) = Picks(emptyList(), visits.toList()).rank(listOf(Pick.of(place(1)), Pick.of(place(2))), Condition(Samples.SATURDAY)).map { it.key }
        assertEquals("별로였던 곳은 뒤로", "p2", rank(Picks.Visit("2026-10-01", "p1", Liked.NO)).first())
        assertEquals("지난주에 간 곳은 뒤로", "p2", rank(Picks.Visit("2027-05-08", "p1", Liked.AGAIN)).first())
        val why = Picks(emptyList(), listOf(Picks.Visit("2027-01-10", "p1", Liked.AGAIN))).rank(listOf(Pick.of(place(1))), Condition(Samples.SATURDAY)).single().why
        assertEquals(listOf("또 가고 싶다고 했어요", "4달 전에 다녀왔어요"), why)
    }

    @Test
    fun everyConditionHasSomethingForEveryAge() {
        // 아무것도 담지 않은 집에서도 어떤 조건이든 고를 것이 있어야 한다.
        for (birth in listOf("2025-06-01", "2022-05-01", "2018-05-01", "2015-05-01")) for (month in 1..12) for (weather in Weather.entries) for (room in Room.entries) for (energy in Energy.entries) {
            val date = Days.format(2027, month, 15)
            val w = Samples.at(WeekendData(children = listOf(Samples.children[0].copy(birth = birth))), today = date)
            val n = w.picks(Condition(date, weather, room, energy), 0).size
            assertTrue("$birth $date $weather $room $energy: $n", n >= 3)
        }
    }

    @Test
    fun ideasAreSound() {
        assertEquals(Ideas.all.size, Ideas.all.map { it.key }.toSet().size)
        Ideas.all.forEach { i ->
            assertTrue(i.key, i.key.all { it in 'a'..'z' } && i.minAge <= i.maxAge && i.effort in 1..3 && i.months.all { it in 1..12 })
            assertTrue(i.key, (i.travel == 0) == (i.inOut == Where.IN && i.travel == 0) && i.how.endsWith("요."))
        }
    }

    @Test
    fun packsFollowAgeAndPlace() {
        val baby = Samples.children[0].copy(birth = "2026-03-01")
        val zoo = Samples.at().pick("zoo")!!
        assertEquals(listOf("기저귀", "분유나 이유식", "물티슈", "여벌 옷", "물", "모자", "선크림", "간식", "유모차"), Packs.of(Samples.SATURDAY, listOf(baby), listOf(zoo)))
        assertEquals("집에서 하면 짐이 없다", listOf("핫케이크 가루", "우유", "달걀"), Packs.of(Samples.SATURDAY, listOf(baby), listOf(Samples.at().pick("pancake")!!)))
    }

    @Test
    fun readsSharedMapText() {
        fun read(t: String) = PlaceText.read(t).let { listOf(it.name, it.address, it.link) }
        assertEquals(listOf("구름빵 도서관", "서울 마포구 성미산로 12", "https://naver.me/abc"), read("[네이버 지도]\n구름빵 도서관\n서울 마포구 성미산로 12\nhttps://naver.me/abc"))
        assertEquals(listOf("구름빵 도서관", "", "https://kko.to/abc"), read("[카카오맵] 구름빵 도서관\nhttps://kko.to/abc"))
        assertEquals(listOf("구름빵 도서관", "", "https://maps.app.goo.gl/abc"), read("구름빵 도서관\nhttps://maps.app.goo.gl/abc"))
        assertEquals(listOf("서울 어린이대공원", "서울 광진구 능동로 216", ""), read("서울 어린이대공원\n서울 광진구 능동로 216"))
        assertEquals(listOf("", "", "https://naver.me/abc"), read("https://naver.me/abc"))
    }

    @Test
    fun yearHasEveryWeekend() {
        val w = Samples.at()
        assertEquals(52, w.year(2027).size)
        assertEquals("2027-01-02", w.year(2027).first().first)
        assertEquals("해마다 모든 주말이 한 번씩", listOf(52, 53), listOf(2027, 2028).map { w.year(it).size })
        val counted = w.year(2027).sumOf { it.second.size }
        assertEquals("평일에 간 것도 그 주에 들어간다", w.past.size, counted)
    }

    @Test
    fun saysAgesAndMoney() {
        assertEquals("21개월", Ages.say("2025-08-13", Samples.TODAY))
        assertEquals("8살", Ages.say("2018-09-02", Samples.TODAY))
        assertEquals(listOf("돈 안 들어요", "5천 원", "3만 원", "1만 5천 원", "1만 2,500 원"), listOf(0, 5000, 30000, 15000, 12500).map(Say::won))
        assertEquals(PlaceKind.FOOD, Samples.places[1].kind)
    }

    @Test
    fun readsDatesAhead() {
        fun read(t: String) = DateInput.parseAhead(t, "2026-12-31")
        assertEquals(listOf("2026-12-31", "2026-12-31", "2026-12-31", "2027-01-01"), listOf("오늘", "12월 31일", "261231", "내일").map(::read))
        assertEquals("2027-03-01", read("3/1"))
        assertEquals("2033-12-28", read("331228"))
        assertEquals("연도까지 적은 지난 날은 그대로", listOf("2026-12-05", "2026-12-30"), listOf("261205", "어제").map(::read))
    }

    @Test
    fun stepsGrowWithLength() {
        assertEquals(listOf(5, 60, 70, 210), listOf(0, 55, 60, 180).map { com.jeiel85.daddyweekend.ui.components.nudge(it, true) })
        assertEquals(listOf(0, 55, 60, 180, 0), listOf(5, 60, 70, 210, 0).map { com.jeiel85.daddyweekend.ui.components.nudge(it, false) })
        assertEquals("다섯 단위가 아닌 값도 맞춘다", listOf(35, 30), listOf(true, false).map { com.jeiel85.daddyweekend.ui.components.nudge(33, it) })
    }
}
