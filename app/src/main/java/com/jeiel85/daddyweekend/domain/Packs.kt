package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.Where

/** 아이 나이와 가는 곳을 보고 챙길 것을 적어 준다. */
object Packs {
    fun of(date: String, children: List<Child>, picks: List<Pick>): List<String> = buildList {
        val out = picks.any { it.travel > 0 || it.inOut != Where.IN }
        if (out) {
            val months = children.map { Ages.months(it.birth, date) }
            if (months.any { it < 36 }) add("기저귀")
            if (months.any { it < 18 }) add("분유나 이유식")
            if (months.any { it < 84 }) { add("물티슈"); add("여벌 옷") }
            add("물")
            if (picks.any { it.inOut != Where.IN }) when (date.substring(5, 7).toIntOrNull()) {
                in 5..9 -> { add("모자"); add("선크림") }
                12, 1, 2 -> add("장갑")
            }
        }
        picks.forEach { pick -> addAll(split(pick.place?.pack ?: pick.idea?.pack.orEmpty())) }
    }.distinct()

    fun split(text: String): List<String> = text.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
