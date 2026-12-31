package com.jeiel85.daddyweekend

import android.app.Application
import com.jeiel85.daddyweekend.data.AppDatabase
import com.jeiel85.daddyweekend.data.PhotoFileStore
import com.jeiel85.daddyweekend.data.SettingsStore
import com.jeiel85.daddyweekend.data.WeekendFiles
import com.jeiel85.daddyweekend.data.WeekendRepository
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.notification.Reminders
import com.jeiel85.daddyweekend.widget.WeekendWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.sync.Mutex
import java.io.File

class WeekendApp : Application() {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val repository by lazy { WeekendRepository(AppDatabase.get(this)) }
    val settings by lazy { SettingsStore.get(this) }
    val store by lazy { PhotoFileStore(File(filesDir, "photos")) }
    val files by lazy { WeekendFiles(this, store) }

    /** 사진 파일과 기록을 함께 바꾸는 일(저장, 백업, 되살리기)이 서로 끼어들지 않게 한다. */
    val photoLock = Mutex()

    /** 기록이 바뀐 뒤 부른다. */
    suspend fun changed() {
        settings.update { it.copy(lastChangeAt = System.currentTimeMillis()) }
        syncOutside()
    }

    /** 앱 밖에 보이는 것(알림, 위젯)을 기록에 맞춘다. */
    suspend fun syncOutside() {
        val now = System.currentTimeMillis()
        val weekend = Weekend(repository.snapshot(), Days.ofMillis(now), Days.minuteOf(now))
        Reminders.sync(this, weekend, settings.settings.value, now)
        WeekendWidget.update(this, weekend)
    }
}
