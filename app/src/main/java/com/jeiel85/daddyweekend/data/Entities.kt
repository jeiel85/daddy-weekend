package com.jeiel85.daddyweekend.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class Where(val label: String) { IN("실내"), OUT("실외"), BOTH("안팎") }

enum class PlaceKind(val label: String) { TRIP("놀 곳"), FOOD("먹을 곳") }

/** 다녀와서 어땠는지. */
enum class Liked(val label: String) { AGAIN("또 가요"), FINE("괜찮아요"), NO("별로예요") }

@Entity(tableName = "children")
data class Child(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val birth: String)

/** 가 보려고 모아 둔 곳. 모르는 값은 비워 둔다. */
@Entity(tableName = "places")
data class Place(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val kind: PlaceKind = PlaceKind.TRIP,
    val address: String = "",
    val link: String = "",
    val inOut: Where = Where.IN,
    /** 집에서 가는 데 걸리는 시간(분). */
    val travel: Int = 30,
    val stay: Int = 90,
    /** 식구 모두 드는 돈. */
    val cost: Int = 0,
    /** 어른이 힘든 정도. 1에서 3. */
    val effort: Int = 2,
    val minAge: Int = 0,
    val maxAge: Int = MAX_AGE,
    /** 쉬는 요일. 일요일이 첫 비트다. */
    val closed: Int = 0,
    /** 여닫는 시각(분). 모르면 -1. */
    val open: Int = -1,
    val close: Int = -1,
    val booking: Boolean = false,
    /** 가져갈 것. 쉼표로 나눈다. */
    val pack: String = "",
    val memo: String = "",
) {
    companion object { const val MAX_AGE = 13 }
}

/** 하루 코스. [date]가 비어 있으면 날을 정하지 않고 담아 둔 것이다. */
@Entity(tableName = "outings", indices = [Index("date")])
data class Outing(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String = "",
    val title: String = "",
    /** 집에서 나서는 시각(분). 나선 뒤에는 실제로 나선 시각이다. */
    val start: Int = 10 * 60,
    /** 마지막 곳에서 집까지(분). */
    val back: Int = 30,
    val started: Boolean = false,
    val done: Boolean = false,
    val cost: Int = 0,
    val memo: String = "",
    val photo: String = "",
)

/** 코스에서 들르는 곳. 고른 뒤에 원래 장소를 고치거나 지워도 바뀌지 않게 따로 적어 둔다. */
@Entity(tableName = "stops", indices = [Index("outingId")])
data class Stop(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val outingId: Long = 0,
    val position: Int = 0,
    val name: String,
    /** 모아 둔 곳에서 골랐으면 그 번호, 아니면 0. */
    val placeId: Long = 0,
    /** 할 거리에서 골랐으면 그 이름표. */
    val idea: String = "",
    val travel: Int = 0,
    val stay: Int = 60,
    /** 예약처럼 꼭 맞춰야 하는 시각(분). 없으면 -1. */
    val fixed: Int = -1,
    /** 실제로 끝낸 시각(분). 아직이면 -1. */
    val left: Int = -1,
    val meal: Boolean = false,
    val note: String = "",
    val liked: Liked? = null,
)

@Entity(tableName = "packs", indices = [Index("outingId")])
data class Pack(@PrimaryKey(autoGenerate = true) val id: Long = 0, val outingId: Long = 0, val text: String, val done: Boolean = false)

data class WeekendData(
    val children: List<Child> = emptyList(),
    val places: List<Place> = emptyList(),
    val outings: List<Outing> = emptyList(),
    val stops: List<Stop> = emptyList(),
    val packs: List<Pack> = emptyList(),
) {
    val photos: List<String> get() = outings.map { it.photo }.filter { it.isNotEmpty() }
    val isEmpty: Boolean get() = children.isEmpty() && places.isEmpty() && outings.isEmpty()
}
