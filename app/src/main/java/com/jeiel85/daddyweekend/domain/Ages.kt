package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Place

object Ages {
    /** 그날의 만 나이. */
    fun at(birth: String, date: String): Int = (date.take(4).toInt() - birth.take(4).toInt() - if (date.drop(5) < birth.drop(5)) 1 else 0).coerceAtLeast(0)

    fun months(birth: String, date: String): Int =
        ((date.take(4).toInt() - birth.take(4).toInt()) * 12 + date.substring(5, 7).toInt() - birth.substring(5, 7).toInt() - if (date.takeLast(2) < birth.takeLast(2)) 1 else 0).coerceAtLeast(0)

    fun say(birth: String, date: String): String = months(birth, date).let { if (it < 24) "${it}개월" else "${it / 12}살" }

    fun fits(child: Child, date: String, min: Int, max: Int): Boolean = at(child.birth, date).let { it >= min && (it <= max || max >= Place.MAX_AGE) }

    fun range(min: Int, max: Int): String = when {
        min == 0 && max >= Place.MAX_AGE -> "나이 상관없음"
        max >= Place.MAX_AGE -> "${min}살부터"
        min == 0 -> "${max}살까지"
        else -> "${min}살에서 ${max}살"
    }
}
