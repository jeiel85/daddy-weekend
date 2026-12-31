package com.jeiel85.daddyweekend.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    /** 나가기 전날 저녁 8시에 챙길 것을 알린다. */
    val notifyEve: Boolean = true,
    /** 출발 한 시간 전에 알린다. */
    val notifyStart: Boolean = true,
    /** 금요일 저녁까지 주말 계획이 없으면 알린다. */
    val notifyFriday: Boolean = false,
    val lastBackupAt: Long = 0,
    /** 기록을 마지막으로 바꾼 때. */
    val lastChangeAt: Long = 0,
) {
    val needsBackup: Boolean get() = lastChangeAt > lastBackupAt
}

class SettingsStore private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val flow = MutableStateFlow(read())
    val settings: StateFlow<Settings> = flow

    @Synchronized
    fun update(change: (Settings) -> Settings) {
        val next = change(flow.value)
        prefs.edit {
            putString("theme", next.theme.name)
            putBoolean("notifyEve", next.notifyEve)
            putBoolean("notifyStart", next.notifyStart)
            putBoolean("notifyFriday", next.notifyFriday)
            putLong("lastBackupAt", next.lastBackupAt)
            putLong("lastChangeAt", next.lastChangeAt)
        }
        flow.value = next
    }

    private fun read() = Settings(
        theme = ThemeMode.entries.firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.SYSTEM,
        notifyEve = prefs.getBoolean("notifyEve", true),
        notifyStart = prefs.getBoolean("notifyStart", true),
        notifyFriday = prefs.getBoolean("notifyFriday", false),
        lastBackupAt = prefs.getLong("lastBackupAt", 0),
        lastChangeAt = prefs.getLong("lastChangeAt", 0),
    )

    companion object {
        @Volatile
        private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(context.applicationContext).also { instance = it }
        }
    }
}
