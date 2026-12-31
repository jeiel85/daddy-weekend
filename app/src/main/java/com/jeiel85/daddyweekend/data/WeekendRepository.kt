package com.jeiel85.daddyweekend.data

import androidx.room.withTransaction
import com.jeiel85.daddyweekend.domain.Course
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.map

class WeekendRepository(private val db: AppDatabase) {
    private val dao = db.dao()

    /** 표마다 따로 알려 오므로, 알림을 받을 때마다 한 번에 다시 읽어 코스와 들를 곳이 어긋나 보이지 않게 한다. */
    val data: Flow<WeekendData> = combine(dao.children(), dao.places(), dao.outings(), dao.stops(), dao.packs()) { _, _, _, _, _ -> }.conflate().map { snapshot() }

    suspend fun snapshot(): WeekendData = db.withTransaction { WeekendData(dao.childrenOnce(), dao.placesOnce(), dao.outingsOnce(), dao.stopsOnce(), dao.packsOnce()) }

    suspend fun save(child: Child) { dao.put(child) }
    suspend fun delete(child: Child) = dao.delete(child)

    /** 적은 곳의 번호를 돌려준다. */
    suspend fun save(place: Place): Long = dao.put(place).let { if (place.id != 0L) place.id else it }
    suspend fun delete(place: Place) = dao.delete(place)

    /** 코스와 들를 곳, 챙길 것을 통째로 바꾼다. 지웠던 코스를 되돌릴 때도 쓴다. */
    suspend fun save(course: Course): Long = db.withTransaction {
        val id = dao.put(course.outing)
        dao.deleteStops(id)
        dao.deletePacks(id)
        dao.insertStops(course.stops.mapIndexed { i, s -> s.copy(outingId = id, position = i) })
        dao.insertPacks(course.packs.map { it.copy(outingId = id) })
        id
    }

    suspend fun delete(course: Course) = db.withTransaction {
        dao.deleteStops(course.outing.id)
        dao.deletePacks(course.outing.id)
        dao.delete(course.outing)
    }

    suspend fun start(id: Long, started: Boolean, start: Int) = dao.start(id, started, start)
    suspend fun leave(stop: Stop, left: Int) = dao.leave(stop.id, left)
    suspend fun check(pack: Pack, done: Boolean) = dao.check(pack.id, done)

    suspend fun replaceAll(data: WeekendData) = db.withTransaction {
        dao.clearChildren(); dao.clearPlaces(); dao.clearOutings(); dao.clearStops(); dao.clearPacks()
        dao.insertChildren(data.children); dao.insertPlaces(data.places); dao.insertOutings(data.outings); dao.insertStops(data.stops); dao.insertPacks(data.packs)
    }
}
