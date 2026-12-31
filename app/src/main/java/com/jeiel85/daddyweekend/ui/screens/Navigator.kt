package com.jeiel85.daddyweekend.ui.screens

import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

enum class Tab(val route: String, val label: String) { WEEKEND("weekend", "주말"), PLACES("places", "갈 곳"), PAST("past", "다녀온 날"), MORE("more", "더보기") }

/** 화면 이동. 그림만 그리는 시험에서는 [nav]가 없다. */
class Navigator(private val nav: NavController?) {
    fun back() { nav?.popBackStack() }

    fun tab(tab: Tab) {
        nav?.navigate(tab.route) {
            popUpTo(nav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun pick(date: String = "") = to("pick?date=$date")
    fun course(id: Long) = to("course/$id")

    /** 새로 짠 코스를 저장한 뒤. 뒤로 가면 고르던 화면이 아니라 처음 탭이 나온다. */
    fun saved(id: Long) {
        nav?.navigate("course/$id") { popUpTo(nav.graph.findStartDestination().id); launchSingleTop = true }
    }

    /** [id]를 고치거나, [again]을 다시 쓰거나, [keys]로 새로 짠다. */
    fun editCourse(id: Long = 0, again: Long = 0, date: String = "", keys: List<String> = emptyList()) = to("course/edit?id=$id&again=$again&date=$date&keys=${keys.joinToString(",")}")
    fun finish(id: Long) = to("finish/$id")
    fun place(id: Long) = to("place/$id")
    fun editPlace(id: Long = 0, shared: Boolean = false) = to("place/edit?id=$id&shared=$shared")
    fun idea(key: String) = to("idea/$key")
    fun children() = to("children")

    private fun to(route: String) { nav?.navigate(route) { launchSingleTop = true } }
}
