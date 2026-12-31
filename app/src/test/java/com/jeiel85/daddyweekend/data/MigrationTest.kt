package com.jeiel85.daddyweekend.data

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Weekend
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 1.0이 만든 표 그대로에서 시작해, 만들거나 담은 코스가 빠지지 않는지 본다. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class MigrationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun version1(fill: SQLiteDatabase.() -> Unit): WeekendData {
        val file = context.getDatabasePath("old.db").also { it.parentFile?.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("CREATE TABLE family_profile (id INTEGER NOT NULL PRIMARY KEY, childAgeGroup TEXT NOT NULL, defaultBudget TEXT NOT NULL, preferredActivity TEXT NOT NULL)")
            db.execSQL("CREATE TABLE course_templates (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, title TEXT NOT NULL, ageGroup TEXT NOT NULL, durationType TEXT NOT NULL, budgetType TEXT NOT NULL, placeType TEXT NOT NULL, dadEnergyLevel TEXT NOT NULL, steps TEXT NOT NULL, preparation TEXT NOT NULL, expectedCost TEXT NOT NULL, memo TEXT NOT NULL, isDefault INTEGER NOT NULL)")
            db.execSQL("CREATE TABLE saved_courses (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, templateId INTEGER, title TEXT NOT NULL, date INTEGER NOT NULL, rating INTEGER NOT NULL, memo TEXT NOT NULL, wantToRepeat INTEGER NOT NULL, steps TEXT NOT NULL, ageGroup TEXT NOT NULL, durationType TEXT NOT NULL, budgetType TEXT NOT NULL, placeType TEXT NOT NULL, dadEnergyLevel TEXT NOT NULL, preparation TEXT NOT NULL, expectedCost TEXT NOT NULL)")
            db.fill()
            db.version = 1
        }
        val room = AppDatabase.open(context, "old.db")
        return try { runBlocking { WeekendRepository(room).snapshot() } } finally { room.close() }
    }

    @Test
    fun keepsWhatTheUserMadeAndSaved() {
        val data = version1 {
            execSQL("INSERT INTO family_profile VALUES (1,'4~7세','무료','실내')")
            execSQL("INSERT INTO course_templates VALUES (1,'앱에 있던 코스','4~7세','1시간','무료','실내','낮음','가||나','물','무료','',1)")
            execSQL("INSERT INTO course_templates VALUES (9,'내가 만든 코스','4~7세','반나절','1만원 이하','실외','보통','공원 가기|| 김밥 먹기 ||||집에 오기','돗자리, 물, ','만 원','그늘이 좋음',0)")
            execSQL("INSERT INTO saved_courses VALUES (1,1,'앱에 있던 코스',1750000000000,3,'아빠가 아이와 주말에 가보고 싶은 코스!',1,'가||나','4~7세','1시간','무료','실내','낮음','','')")
        }
        val courses = Weekend(data, "2027-01-01", 600).kept.associateBy { it.outing.title }
        assertEquals(setOf("내가 만든 코스", "앱에 있던 코스"), courses.keys)
        val mine = courses.getValue("내가 만든 코스")
        assertEquals(listOf("공원 가기" to 80, "김밥 먹기" to 80, "집에 오기" to 80), mine.stops.map { it.name to it.stay })
        assertEquals(listOf("돗자리", "물"), mine.packs.map { it.text })
        assertEquals("그늘이 좋음\n비용: 만 원", mine.outing.memo)
        val saved = courses.getValue("앱에 있던 코스")
        assertEquals("저절로 적히던 메모는 빼고 별점은 옮긴다", "별점 3점, 또 하고 싶음 (${Days.ofMillis(1750000000000).let { "${it.take(4)}년 ${Days.monthDay(it)}" }}에 담음)", saved.outing.memo)
        assertEquals(listOf(30, 30), saved.stops.map { it.stay })
        assertEquals(emptyList<Place>(), data.places)
    }

    @Test
    fun anEmptyOldBookOpens() = assertEquals(WeekendData(), version1 { })
}
