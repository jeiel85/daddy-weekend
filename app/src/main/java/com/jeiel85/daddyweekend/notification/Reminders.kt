package com.jeiel85.daddyweekend.notification

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.jeiel85.daddyweekend.MainActivity
import com.jeiel85.daddyweekend.R
import com.jeiel85.daddyweekend.WeekendApp
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Say
import com.jeiel85.daddyweekend.domain.Weekend
import kotlinx.coroutines.launch

/** 알람 번호는 종류 × 100000 + 코스 번호. 코스가 없는 알람은 0이다. */
enum class ReminderType(val number: Int) {
    EVE(1), START(2), FRIDAY(3),
    /** 자정 조금 뒤에 위젯을 새 날로 바꾼다. 소리도 글도 없다. */
    NEW_DAY(4);

    fun code(id: Long = 0) = number * 100_000 + id.toInt()

    companion object {
        fun of(code: Int) = entries.firstOrNull { it.number == code / 100_000 }
        fun idOf(code: Int): Long = (code % 100_000).toLong()
    }
}

data class ReminderText(val title: String, val body: String)

object Reminders {
    const val CHANNEL_ID = "reminders"
    const val EVENING = 20 * 60
    const val BEFORE = 60
    private const val EXTRA_CODE = "code"
    private const val HOUR = 3_600_000L
    private val ABOUT_COURSE = setOf(ReminderType.EVE, ReminderType.START)
    private const val WINDOW = 10 * 60_000L
    /** 같은 알람을 하나 더 거는 번호. */
    private const val IDLE = 1_000_000

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "주말 코스", NotificationManager.IMPORTANCE_DEFAULT)
            .apply { description = "나가기 전날 저녁에 챙길 것을, 출발하기 한 시간 전에 갈 곳을 알려 줍니다" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    /** 지금 기록과 설정대로라면 울려야 할 알람(번호 → 시각). */
    fun plan(weekend: Weekend, settings: Settings, now: Long): Map<Int, Long> = buildMap {
        weekend.coming.filter { !it.outing.started }.forEach { course ->
            val o = course.outing
            if (settings.notifyEve) put(ReminderType.EVE.code(o.id), Days.at(Days.plus(o.date, -1), EVENING))
            if (settings.notifyStart) put(ReminderType.START.code(o.id), Days.at(o.date, o.start) - BEFORE * 60_000L)
        }
        if (settings.notifyFriday) {
            val friday = Days.at(Days.plus(weekend.saturday, -1), EVENING)
            put(ReminderType.FRIDAY.code(), if (friday > now) friday else Days.at(Days.plus(weekend.saturday, 6), EVENING))
        }
        put(ReminderType.NEW_DAY.code(), Days.at(Days.plus(weekend.today, 1), 5))
    }.filterValues { it > now }

    /** 예약된 알람을 기록에 맞춘다. */
    @Synchronized
    fun sync(context: Context, weekend: Weekend, settings: Settings, now: Long) {
        val prefs = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)
        val before = prefs.all.mapNotNull { (key, value) -> key.toIntOrNull()?.let { it to (value as Long) } }.toMap()
        val plan = plan(weekend, settings, now)
        // 알람은 정한 시각보다 늦게 올 수 있다. 막 지난 알람을 거두면 알림이 사라지므로 한 시간은 그대로 둔다. 울릴 때 글을 다시 만들어 보일지 정한다.
        val waiting = before.filter { (code, at) -> code !in plan && at <= now && now - at < HOUR }
        (before.keys - plan.keys - waiting.keys).forEach { cancel(context, it) }
        plan.forEach { (code, at) -> schedule(context, code, at) }
        // 나섰거나 지운 코스의 알림이 알림창에 남아 있으면 치운다.
        val open = weekend.coming.filter { !it.outing.started }.map { it.outing.id }.toSet()
        context.getSystemService(NotificationManager::class.java).let { manager ->
            manager.activeNotifications.map { it.id }.filter { ReminderType.of(it) in ABOUT_COURSE && ReminderType.idOf(it) !in open }.forEach(manager::cancel)
        }
        prefs.edit { clear(); (plan + waiting).forEach { (code, at) -> putLong(code.toString(), at) } }
    }

    /** 알람 하나에 두 번 울린다. 먼저 온 것만 true. */
    @Synchronized
    fun take(context: Context, code: Int, now: Long): Boolean {
        val prefs = context.getSharedPreferences("alarms", Context.MODE_PRIVATE)
        val at = prefs.getLong(code.toString(), 0)
        if (at == 0L || at > now) return false
        prefs.edit { remove(code.toString()) }
        cancel(context, code)
        return true
    }

    private fun pending(context: Context, code: Int, idle: Boolean): PendingIntent = PendingIntent.getBroadcast(
        context, if (idle) code + IDLE else code, Intent(context, AlarmReceiver::class.java).putExtra(EXTRA_CODE, code),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun schedule(context: Context, code: Int, at: Long) {
        val manager = context.getSystemService(AlarmManager::class.java)
        // 정확한 알람 권한 없이 쓸 수 있는 가장 좁은 폭이 10분이다. 휴대폰이 깊이 잠들면 이것은 미뤄지므로, 늦더라도 잠든 동안 울리는 것을 하나 더 건다.
        manager.setWindow(AlarmManager.RTC_WAKEUP, at, WINDOW, pending(context, code, false))
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pending(context, code, true))
    }

    private fun cancel(context: Context, code: Int) {
        val manager = context.getSystemService(AlarmManager::class.java)
        listOf(false, true).map { pending(context, code, it) }.forEach { manager.cancel(it); it.cancel() }
    }

    /** 울릴 때 기록을 다시 읽어 글을 만든다. 그사이 껐거나 지웠거나 이미 나섰으면 null. */
    fun text(code: Int, weekend: Weekend, settings: Settings): ReminderText? {
        val course = weekend.course(ReminderType.idOf(code))?.takeIf { !it.outing.started && !it.outing.done }
        return when (ReminderType.of(code)) {
            ReminderType.EVE -> course?.takeIf { settings.notifyEve && it.outing.date == Days.plus(weekend.today, 1) }?.let {
                ReminderText("내일 ${Say.clock(it.outing.start)}에 나가요", it.title + left(it.packs.filter { p -> !p.done }.map { p -> p.text }))
            }
            ReminderType.START -> course?.takeIf { settings.notifyStart && it.outing.date == weekend.today && weekend.now < it.outing.start }?.let {
                ReminderText("${Say.clock(it.outing.start)}에 출발해요", it.title + left(it.packs.filter { p -> !p.done }.map { p -> p.text }))
            }
            ReminderType.FRIDAY -> if (!settings.notifyFriday || Days.dayOfWeek(weekend.today) != 5 || weekend.coming.any { Days.between(weekend.today, it.outing.date) <= 2 }) null
            else ReminderText("이번 주말에 정한 것이 없어요", "날씨와 시간을 고르면 갈 만한 곳을 골라 줘요")
            else -> null
        }
    }

    private fun left(items: List<String>) = if (items.isEmpty()) "" else "\n챙길 것: " + items.joinToString(", ")

    @SuppressLint("MissingPermission")
    fun show(context: Context, code: Int, text: ReminderText) {
        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle(text.title).setContentText(text.body).setAutoCancel(true)
            .setContentIntent(open(context, code, if (ReminderType.of(code) == ReminderType.FRIDAY) MainActivity.ACTION_PICK else MainActivity.ACTION_COURSE, ReminderType.idOf(code)))
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.body)).build()
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) manager.notify(code, notification)
        else Log.i("Reminders", "알림이 꺼져 있어 $code 를 보이지 않음")
    }

    /** 앱의 정해진 화면을 여는 인텐트. */
    fun open(context: Context, code: Int, action: String, id: Long): PendingIntent = PendingIntent.getActivity(
        context, code,
        Intent(context, MainActivity::class.java).setAction(action).putExtra(MainActivity.EXTRA_ID, id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun codeOf(intent: Intent): Int = intent.getIntExtra(EXTRA_CODE, 0)
}

/** 브로드캐스트가 끝나기 전에 일을 마친다. */
internal fun BroadcastReceiver.withApp(context: Context, work: suspend (WeekendApp) -> Unit) {
    val app = context.applicationContext as WeekendApp
    val pending = goAsync()
    app.scope.launch {
        try {
            work(app)
        } catch (e: Exception) {
            // 수신기에는 보여 줄 화면이 없다. 다음에 앱을 열면 다시 맞춘다.
            Log.e("Reminders", "받은 일을 처리하지 못함", e)
        } finally {
            pending.finish()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = withApp(context) { app ->
        val code = Reminders.codeOf(intent)
        val now = System.currentTimeMillis()
        if (Reminders.take(app, code, now)) {
            val weekend = Weekend(app.repository.snapshot(), Days.ofMillis(now), Days.minuteOf(now))
            Reminders.text(code, weekend, app.settings.settings.value)?.let { Reminders.show(app, code, it) }
        }
        app.syncOutside()
    }
}

/** 재부팅과 앱 업데이트로 사라진 알람을 다시 예약한다. 날짜나 시간대를 바꿔도 다시 센다. */
class RestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action in ACTIONS) withApp(context) { it.syncOutside() }
    }

    private companion object {
        val ACTIONS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)
    }
}
