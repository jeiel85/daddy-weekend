package com.jeiel85.daddyweekend.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WeekendDao {
    @Query("SELECT * FROM children ORDER BY birth, id") fun children(): Flow<List<Child>>
    @Query("SELECT * FROM places ORDER BY id DESC") fun places(): Flow<List<Place>>
    @Query("SELECT * FROM outings ORDER BY id") fun outings(): Flow<List<Outing>>
    @Query("SELECT * FROM stops ORDER BY outingId, position") fun stops(): Flow<List<Stop>>
    @Query("SELECT * FROM packs ORDER BY id") fun packs(): Flow<List<Pack>>

    @Query("SELECT * FROM children ORDER BY birth, id") suspend fun childrenOnce(): List<Child>
    @Query("SELECT * FROM places ORDER BY id DESC") suspend fun placesOnce(): List<Place>
    @Query("SELECT * FROM outings ORDER BY id") suspend fun outingsOnce(): List<Outing>
    @Query("SELECT * FROM stops ORDER BY outingId, position") suspend fun stopsOnce(): List<Stop>
    @Query("SELECT * FROM packs ORDER BY id") suspend fun packsOnce(): List<Pack>

    @Upsert suspend fun put(child: Child): Long
    @Upsert suspend fun put(place: Place): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(outing: Outing): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertStops(stops: List<Stop>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertPacks(packs: List<Pack>)
    @Insert suspend fun insertChildren(children: List<Child>)
    @Insert suspend fun insertPlaces(places: List<Place>)
    @Insert suspend fun insertOutings(outings: List<Outing>)

    @Delete suspend fun delete(child: Child)
    @Delete suspend fun delete(place: Place)
    @Delete suspend fun delete(outing: Outing)
    @Query("DELETE FROM stops WHERE outingId = :outing") suspend fun deleteStops(outing: Long)
    @Query("DELETE FROM packs WHERE outingId = :outing") suspend fun deletePacks(outing: Long)

    @Query("UPDATE outings SET started = :started, start = :start WHERE id = :id") suspend fun start(id: Long, started: Boolean, start: Int)
    @Query("UPDATE stops SET `left` = :left WHERE id = :id") suspend fun leave(id: Long, left: Int)
    @Query("UPDATE packs SET done = :done WHERE id = :id") suspend fun check(id: Long, done: Boolean)

    @Query("DELETE FROM children") suspend fun clearChildren()
    @Query("DELETE FROM places") suspend fun clearPlaces()
    @Query("DELETE FROM outings") suspend fun clearOutings()
    @Query("DELETE FROM stops") suspend fun clearStops()
    @Query("DELETE FROM packs") suspend fun clearPacks()
}
