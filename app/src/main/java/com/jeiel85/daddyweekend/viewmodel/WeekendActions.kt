package com.jeiel85.daddyweekend.viewmodel

import android.net.Uri
import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.domain.Course

/** 화면이 부르는 일. */
interface WeekendActions {
    fun save(child: Child, done: () -> Unit)
    fun delete(child: Child)
    fun save(place: Place, done: (Long) -> Unit, failed: () -> Unit)
    fun delete(place: Place)
    fun save(course: Course, done: (Long) -> Unit, failed: () -> Unit)
    fun delete(course: Course)

    /** 지금 집을 나섰다. */
    fun leaveHome(course: Course)
    /** 지금 [stop]을 끝냈다. */
    fun finish(stop: Stop)
    fun check(pack: Pack, done: Boolean)

    /** 고른 사진을 줄여 앱 안에 둔다. 저장된 이름을 돌려준다. */
    fun addPhoto(uri: Uri, done: (String) -> Unit)

    fun createBackup(uri: Uri)
    fun openBackup(uri: Uri)
    fun confirmRestore()
    fun cancelRestore()
    fun clearAll()
    fun updateSettings(change: (Settings) -> Settings)
    fun notify(text: String)
}

/** 아래에 잠깐 보이는 알림. */
data class Notice(val text: String, val undo: (() -> Unit)? = null)

/** 앱 밖에서 부탁한 화면. */
sealed interface Request {
    data class Shared(val text: String) : Request
    data class Open(val course: Long) : Request
    data object Pick : Request
}
