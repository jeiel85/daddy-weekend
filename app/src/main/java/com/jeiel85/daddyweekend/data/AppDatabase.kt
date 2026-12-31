package com.jeiel85.daddyweekend.data

import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jeiel85.daddyweekend.domain.OldCourse
import com.jeiel85.daddyweekend.domain.OldMark
import com.jeiel85.daddyweekend.domain.OldWeekend

@Database(entities = [Child::class, Place::class, Outing::class, Stop::class, Pack::class], version = 2, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): WeekendDao

    companion object {
        const val NAME = "weekend_dad_db"

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: open(context.applicationContext, NAME).also { instance = it }
        }

        // 업그레이드 경로가 빠지면 기록을 비우는 대신 여는 데 실패해야 한다. 그래서 fallbackToDestructiveMigration을 쓰지 않는다.
        fun open(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(FROM_1_TO_2).build()

        /** 1.0에서 만들거나 담은 코스를 '담아 둔 코스'로 옮긴다. 앱에 들어 있던 코스 8개는 옮기지 않는다. */
        val FROM_1_TO_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = "title, steps, durationType, preparation, expectedCost, memo"
                fun course(c: Cursor) = OldCourse(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5))
                val made = db.read("SELECT $columns FROM course_templates WHERE isDefault = 0 ORDER BY id", ::course)
                val saved = db.read("SELECT $columns, date, rating, wantToRepeat FROM saved_courses ORDER BY date, id") { course(it).copy(mark = OldMark(it.getLong(6), it.getInt(7), it.getInt(8) != 0)) }
                listOf("family_profile", "course_templates", "saved_courses").forEach { db.execSQL("DROP TABLE $it") }
                TABLES.forEach(db::execSQL)
                (made + saved).map(OldWeekend::convert).forEachIndexed { i, course ->
                    val id = i + 1L
                    val o = course.outing
                    db.execSQL(
                        "INSERT INTO outings (id, date, title, start, back, started, done, cost, memo, photo) VALUES (?,?,?,?,?,0,0,0,?,'')",
                        arrayOf<Any?>(id, o.date, o.title, o.start, o.back, o.memo),
                    )
                    course.stops.forEach { s ->
                        db.execSQL(
                            "INSERT INTO stops (outingId, position, name, placeId, idea, travel, stay, fixed, `left`, meal, note, liked) VALUES (?,?,?,0,'',?,?,-1,-1,0,'',NULL)",
                            arrayOf<Any?>(id, s.position, s.name, s.travel, s.stay),
                        )
                    }
                    course.packs.forEach { db.execSQL("INSERT INTO packs (outingId, text, done) VALUES (?,?,0)", arrayOf<Any?>(id, it.text)) }
                }
            }
        }

        private val TABLES = listOf(
            "CREATE TABLE IF NOT EXISTS `children` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `birth` TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `places` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `kind` TEXT NOT NULL, `address` TEXT NOT NULL, `link` TEXT NOT NULL, `inOut` TEXT NOT NULL, `travel` INTEGER NOT NULL, `stay` INTEGER NOT NULL, `cost` INTEGER NOT NULL, `effort` INTEGER NOT NULL, `minAge` INTEGER NOT NULL, `maxAge` INTEGER NOT NULL, `closed` INTEGER NOT NULL, `open` INTEGER NOT NULL, `close` INTEGER NOT NULL, `booking` INTEGER NOT NULL, `pack` TEXT NOT NULL, `memo` TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS `outings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `title` TEXT NOT NULL, `start` INTEGER NOT NULL, `back` INTEGER NOT NULL, `started` INTEGER NOT NULL, `done` INTEGER NOT NULL, `cost` INTEGER NOT NULL, `memo` TEXT NOT NULL, `photo` TEXT NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_outings_date` ON `outings` (`date`)",
            "CREATE TABLE IF NOT EXISTS `stops` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `outingId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `name` TEXT NOT NULL, `placeId` INTEGER NOT NULL, `idea` TEXT NOT NULL, `travel` INTEGER NOT NULL, `stay` INTEGER NOT NULL, `fixed` INTEGER NOT NULL, `left` INTEGER NOT NULL, `meal` INTEGER NOT NULL, `note` TEXT NOT NULL, `liked` TEXT)",
            "CREATE INDEX IF NOT EXISTS `index_stops_outingId` ON `stops` (`outingId`)",
            "CREATE TABLE IF NOT EXISTS `packs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `outingId` INTEGER NOT NULL, `text` TEXT NOT NULL, `done` INTEGER NOT NULL)",
            "CREATE INDEX IF NOT EXISTS `index_packs_outingId` ON `packs` (`outingId`)",
        )

        private fun <T> SupportSQLiteDatabase.read(sql: String, row: (Cursor) -> T): List<T> =
            query(sql).use { c -> buildList { while (c.moveToNext()) add(row(c)) } }
    }
}
