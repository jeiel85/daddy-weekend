package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Stop

/** 1.0에서 담은 날과 별점, 또 하고 싶은지. */
data class OldMark(val savedAt: Long, val rating: Int, val again: Boolean)

/** 1.0의 코스 한 줄. 직접 만든 것과 '내 코스'에 담은 것이 같은 모양이다. */
data class OldCourse(val title: String, val steps: String, val length: String, val pack: String, val cost: String, val memo: String, val mark: OldMark? = null)

/** 1.0의 코스를 날을 정하지 않은 '담아 둔 코스'로 바꾼다. 1.0은 담은 날만 적고 언제 다녀왔는지는 적지 않았다. */
object OldWeekend {
    /** 1.0이 담을 때 저절로 적던 메모. 사용자가 쓴 글이 아니라 옮기지 않는다. */
    private const val AUTO_MEMO = "아빠가 아이와 주말에 가보고 싶은 코스!"

    fun convert(old: OldCourse): Course {
        val steps = old.steps.split("||").map { it.trim() }.filter { it.isNotEmpty() }
        val total = when (old.length) { "1시간" -> 60; "2~3시간" -> 150; "반나절" -> 240; "하루" -> 420; else -> 120 }
        val each = if (steps.isEmpty()) 0 else (total / steps.size + 4) / 5 * 5
        val memo = listOfNotNull(old.memo.trim().takeIf { it.isNotEmpty() && it != AUTO_MEMO }, old.cost.trim().takeIf { it.isNotEmpty() }?.let { "비용: $it" },
            old.mark?.let { "별점 ${it.rating}점" + (if (it.again) ", 또 하고 싶음" else "") + " (${Days.monthDay(Days.ofMillis(it.savedAt)).let { day -> "${Days.ofMillis(it.savedAt).take(4)}년 $day" }}에 담음)" },
        ).joinToString("\n")
        return Course(
            Outing(title = old.title.trim(), back = 0, memo = memo),
            steps.mapIndexed { i, s -> Stop(position = i, name = s, stay = each) },
            Packs.split(old.pack).map { Pack(text = it) },
        )
    }
}
