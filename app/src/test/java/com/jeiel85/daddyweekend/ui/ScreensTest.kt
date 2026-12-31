package com.jeiel85.daddyweekend.ui

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.ui.components.LocalPhotos
import com.jeiel85.daddyweekend.ui.components.PhotoLoader
import com.jeiel85.daddyweekend.ui.screens.AddStopScreen
import com.jeiel85.daddyweekend.ui.screens.ChildrenScreen
import com.jeiel85.daddyweekend.ui.screens.CourseEditScreen
import com.jeiel85.daddyweekend.ui.screens.CourseScreen
import com.jeiel85.daddyweekend.ui.screens.FinishScreen
import com.jeiel85.daddyweekend.ui.screens.IdeaScreen
import com.jeiel85.daddyweekend.ui.screens.MoreScreen
import com.jeiel85.daddyweekend.ui.screens.Navigator
import com.jeiel85.daddyweekend.ui.screens.PastScreen
import com.jeiel85.daddyweekend.ui.screens.PickScreen
import com.jeiel85.daddyweekend.ui.screens.PlaceEditScreen
import com.jeiel85.daddyweekend.ui.screens.PlaceScreen
import com.jeiel85.daddyweekend.ui.screens.PlacesScreen
import com.jeiel85.daddyweekend.ui.screens.Tab
import com.jeiel85.daddyweekend.ui.screens.Tabs
import com.jeiel85.daddyweekend.ui.screens.WeekendScreen
import com.jeiel85.daddyweekend.ui.theme.LocalInk
import com.jeiel85.daddyweekend.ui.theme.WeekendTheme
import com.jeiel85.daddyweekend.viewmodel.WeekendActions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.lang.reflect.Proxy

/** 화면마다 그림을 남긴다. 그리다 죽거나 끝나지 않는 화면을 잡고, 사람이 그림을 보고 모양을 확인한다. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class ScreensTest(private val shot: Shot) {
    @get:Rule val rule = createComposeRule()

    class Shot(val name: String, val device: String = PHONE, val dark: Boolean = false, val font: Float = 1f, val tab: Tab? = null, val content: @Composable () -> Unit) {
        override fun toString() = name
    }

    @Test
    fun draw() {
        RuntimeEnvironment.setQualifiers(shot.device)
        RuntimeEnvironment.setFontScale(shot.font)
        rule.setContent {
            WeekendTheme(shot.dark) {
                CompositionLocalProvider(LocalContentColor provides LocalInk.current.ink, LocalPhotos provides Drawn) {
                    Column(Modifier.fillMaxSize().background(LocalInk.current.paper)) {
                        Box(Modifier.weight(1f)) { shot.content() }
                        shot.tab?.let { Tabs(it) {} }
                    }
                }
            }
        }
        rule.onRoot().captureRoboImage("build/screens/${shot.name}.png")
    }

    /** 사진 대신 그린 언덕. */
    private object Drawn : PhotoLoader {
        private val image = ImageBitmap(400, 300).also {
            val canvas = Canvas(it)
            canvas.drawRect(0f, 0f, 400f, 300f, Paint().apply { color = Color(0xFFB9D9EA) })
            canvas.drawCircle(Offset(310f, 70f), 30f, Paint().apply { color = Color(0xFFFFE08A) })
            canvas.drawOval(-120f, 170f, 280f, 480f, Paint().apply { color = Color(0xFF7FAE6B) })
            canvas.drawOval(140f, 190f, 560f, 520f, Paint().apply { color = Color(0xFF5E9158) })
        }
        override fun ready(name: String, edge: Int) = image
        override suspend fun load(name: String, edge: Int) = image
    }

    companion object {
        private const val PHONE = "ko-rKR-w392dp-h780dp-port-notnight-420dpi"
        private const val TALL = "ko-rKR-w392dp-h1500dp-port-notnight-420dpi"
        private const val SMALL = "ko-rKR-w340dp-h680dp-port-notnight-320dpi"
        private const val TABLET = "ko-rKR-w900dp-h1280dp-port-notnight-240dpi"

        private val go = Navigator(null)
        private val actions = Proxy.newProxyInstance(WeekendActions::class.java.classLoader, arrayOf(WeekendActions::class.java)) { self, method, args ->
            if (method.name == "equals") self === args[0] else if (method.name == "hashCode") 0 else null
        } as WeekendActions
        private val w = Samples.at()
        private val empty = Samples.at(WeekendData())
        private val out = Samples.at(Samples.outside, Samples.SATURDAY, "13:40")
        private val morning = Samples.at(today = Samples.SATURDAY, clock = "08:50")
        private const val SHARED = "[네이버 지도]\n구름빵 만화 도서관\n서울 마포구 성미산로 12\nhttps://naver.me/abc123"

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun shots(): List<Array<Any>> = listOf(
            Shot("weekend", tab = Tab.WEEKEND) { WeekendScreen(w, actions, go) },
            Shot("weekend-empty", tab = Tab.WEEKEND) { WeekendScreen(empty, actions, go) },
            Shot("weekend-out", tab = Tab.WEEKEND) { WeekendScreen(out, actions, go) },
            Shot("weekend-unfinished", tab = Tab.WEEKEND) { WeekendScreen(Samples.at(today = "2027-05-16"), actions, go) },
            Shot("weekend-dark", dark = true, tab = Tab.WEEKEND) { WeekendScreen(out, actions, go) },
            Shot("weekend-big", SMALL, font = 1.5f, tab = Tab.WEEKEND) { WeekendScreen(morning, actions, go) },
            Shot("weekend-tablet", TABLET, tab = Tab.WEEKEND) { WeekendScreen(w, actions, go) },
            Shot("pick") { PickScreen(w, go, "") },
            Shot("pick-tall", TALL) { PickScreen(empty, go, "") },
            Shot("pick-big", SMALL, font = 1.5f) { PickScreen(w, go, "") },
            Shot("course", TALL) { CourseScreen(w, actions, go, 1) },
            Shot("course-morning") { CourseScreen(morning, actions, go, 1) },
            Shot("course-out", TALL) { CourseScreen(out, actions, go, 1) },
            Shot("course-done", TALL) { CourseScreen(w, actions, go, 20) },
            Shot("course-kept") { CourseScreen(w, actions, go, 3) },
            Shot("course-big", SMALL, font = 1.5f) { CourseScreen(w, actions, go, 1) },
            Shot("edit", TALL) { CourseEditScreen(w, actions, go, 1) },
            Shot("edit-new", TALL) { CourseEditScreen(w, actions, go, 0, keys = listOf("p1", "p3")) },
            Shot("edit-dark", dark = true) { CourseEditScreen(w, actions, go, 1) },
            Shot("add") { AddStopScreen(w, {}, {}) },
            Shot("finish", TALL) { FinishScreen(out, actions, go, 1) },
            Shot("places", tab = Tab.PLACES) { PlacesScreen(w, go) },
            Shot("places-ideas", tab = Tab.PLACES) { PlacesScreen(empty, go) },
            Shot("place", TALL) { PlaceScreen(w, actions, go, 1) },
            Shot("idea") { IdeaScreen(w, go, "valley") },
            Shot("place-edit", TALL) { PlaceEditScreen(w, actions, go, 0, SHARED) },
            Shot("past", TALL, tab = Tab.PAST) { PastScreen(w, go) },
            Shot("past-empty", tab = Tab.PAST) { PastScreen(empty, go) },
            Shot("past-dark", dark = true, tab = Tab.PAST) { PastScreen(w, go) },
            Shot("past-big", SMALL, font = 1.5f, tab = Tab.PAST) { PastScreen(w, go) },
            Shot("more", TALL, tab = Tab.MORE) { MoreScreen(w, Settings(lastBackupAt = Samples.millis("2027-05-02", "10:00"), lastChangeAt = Samples.millis("2027-05-05", "10:00")), actions, go, {}, {}) },
            Shot("past-store", tab = Tab.PAST) { PastScreen(w, go) },
            Shot("edit-store") { CourseEditScreen(w, actions, go, 1) },
            Shot("place-store") { PlaceScreen(w, actions, go, 1) },
            Shot("finish-store") { FinishScreen(out, actions, go, 1) },
            Shot("children") { ChildrenScreen(w, actions, go) },
        ).map { arrayOf(it) }
    }
}
