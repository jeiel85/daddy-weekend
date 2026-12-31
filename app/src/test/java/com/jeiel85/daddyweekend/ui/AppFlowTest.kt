package com.jeiel85.daddyweekend.ui

import android.content.Intent
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.daddyweekend.MainActivity
import com.jeiel85.daddyweekend.WeekendApp
import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.domain.Course
import com.jeiel85.daddyweekend.domain.Days
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 진짜 앱을 띄워 사람이 하는 순서대로 누르고, 저장된 것으로 확인한다. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ko-rKR-w392dp-h820dp-port-notnight-420dpi")
class AppFlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val app: WeekendApp = ApplicationProvider.getApplicationContext()
    private var scenario: ActivityScenario<MainActivity>? = null
    private val today = Days.today()

    private fun data() = runBlocking { app.repository.snapshot() }
    private fun shown() = rule.onAllNodes(isRoot()).fetchSemanticsNodes().flatMap { root -> generateSequence(listOf(root)) { level -> level.flatMap { it.children }.takeIf { it.isNotEmpty() } }.flatten() }
        .flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty() }.joinToString(" | ")
    private fun wait(what: String, check: () -> Boolean) = try {
        // 화면의 일은 메인 루퍼에서 이어지므로, 저장된 것만 들여다볼 때도 루퍼를 돌려 준다.
        rule.waitUntil(10_000) { rule.waitForIdle(); check() }
    } catch (e: ComposeTimeoutException) {
        throw AssertionError("$what 기다리다 멈춤. 화면: ${shown()}", e)
    }
    private fun waitFor(text: String) = wait("'$text'") { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    private fun tap(text: String) { waitFor(text); rule.onAllNodesWithText(text).onLast().performClick() }
    private fun scrollTap(text: String) { waitFor(text); rule.onAllNodesWithText(text).onFirst().performScrollTo().performClick() }
    private fun tapIcon(name: String) { wait("$name 단추") { rule.onAllNodesWithContentDescription(name).fetchSemanticsNodes().isNotEmpty() }; rule.onAllNodesWithContentDescription(name).onFirst().performClick() }
    private fun type(label: String, text: String) = rule.onAllNodes(hasSetTextAction() and hasText(label, substring = true)).onFirst().performScrollTo().performTextInput(text)

    @Before
    fun empty() {
        // 앞 시험의 앱을 붙든 채로 남은 것을 비운다.
        ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance").apply { isAccessible = true }.set(null, null)
        runBlocking { app.repository.replaceAll(WeekendData()) }
        app.settings.update { Settings() }
    }

    @After fun close() { scenario?.close() }

    private fun open(intent: Intent = Intent(Intent.ACTION_MAIN)) { scenario = ActivityScenario.launch(Intent(app, MainActivity::class.java).setAction(intent.action).apply { intent.extras?.let(::putExtras) }) }
    private fun keep(course: Course) = runBlocking { app.repository.save(course) }

    @Test
    fun fromSharedPlaceToARecord() {
        open(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "[네이버 지도]\n구름빵 도서관\n서울 마포구 성미산로 12\nhttps://naver.me/abc"))
        waitFor("갈 곳 담기")
        tap("저장")
        wait("갈 곳이 담기기를") { data().places.isNotEmpty() }
        assertEquals("구름빵 도서관" to "https://naver.me/abc", data().places.single().run { name to link })

        val id = data().places.single().id
        tap("갈 곳")
        tap("구름빵 도서관")
        tap("코스 짜기")
        waitFor("집에서 출발")
        scrollTap("오늘")
        tap("저장")
        wait("코스가 저장되기를") { data().outings.isNotEmpty() }
        assertEquals(today, data().outings.single().date)
        assertEquals(id, data().stops.single().placeId)

        tap("출발했어요")
        wait("나서기를") { data().outings.single().started }
        tap("'구름빵 도서관' 끝났어요")
        wait("끝나기를") { data().stops.single().left >= 0 }
        tap("다녀온 기록 남기기")
        waitFor("어땠어요?")
        tap("또 가요")
        type("쓴 돈", "12000")
        tap("저장")
        wait("기록되기를") { data().outings.single().done }
        assertEquals(12000, data().outings.single().cost)
        assertEquals(Liked.AGAIN, data().stops.single().liked)
        waitFor("이 코스 다시 쓰기")
    }

    @Test
    fun sharingTheSamePlaceOpensIt() {
        runBlocking { app.repository.save(Place(name = "구름빵 도서관", link = "https://naver.me/abc", memo = "2층이 조용해요")) }
        open(Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "구름빵 도서관\nhttps://naver.me/abc"))
        waitFor("2층이 조용해요")
        assertEquals(1, data().places.size)
    }

    @Test
    fun pickSeveralAndPlan() {
        runBlocking { app.repository.save(Child(name = "서준", birth = Days.plusMonths(today, -72))) }
        open()
        tap("날씨와 시간으로 고르기")
        waitFor("맞는 것")
        val boxes = rule.onAllNodesWithContentDescription("코스에 넣기", substring = true)
        boxes[0].performClick(); boxes[1].performClick()
        tap("2곳 이어서 코스 짜기")
        waitFor("들를 곳 더하기")
        scrollTap("날은 나중에")
        tap("담아 두기")
        wait("담기기를") { data().outings.isNotEmpty() }
        assertEquals("" to 2, data().outings.single().date to data().stops.size)
        waitFor("날 정하기")
    }

    @Test
    fun writeAStopAndMoveIt() {
        val id = keep(Course(Outing(date = Days.plus(today, 3)), listOf(Stop(name = "공원", travel = 10), Stop(name = "빵집", travel = 5)), listOf(Pack(text = "물", done = true))))
        open(Intent(MainActivity.ACTION_COURSE).putExtra(MainActivity.EXTRA_ID, id))
        tapIcon("고치기")
        scrollTap("빵집")
        tapIcon("앞으로 옮기기")
        scrollTap("들를 곳 더하기")
        type("이름", "할머니 댁 들르기")
        tap("'할머니 댁 들르기' 넣기")
        waitFor("들를 곳 더하기")
        tap("저장")
        wait("고쳐지기를") { data().stops.size == 3 }
        assertEquals(listOf("빵집", "공원", "할머니 댁 들르기"), data().stops.map { it.name })
        assertTrue("챙긴 표시가 남는다", data().packs.first { it.text == "물" }.done)
        assertEquals(id, data().outings.single().id)
    }

    @Test
    fun checkPacksAndUndoDelete() {
        val id = keep(Course(Outing(date = Days.plus(today, 3)), listOf(Stop(name = "공원")), listOf(Pack(text = "돗자리"))))
        open(Intent(MainActivity.ACTION_COURSE).putExtra(MainActivity.EXTRA_ID, id))
        waitFor("챙길 것")
        scrollTap("돗자리")
        wait("챙기기를") { data().packs.single().done }
        tapIcon("지우기")
        wait("지워지기를") { data().outings.isEmpty() }
        assertTrue(data().stops.isEmpty() && data().packs.isEmpty())
        tap("되돌리기")
        wait("돌아오기를") { data().outings.size == 1 }
        assertEquals("돗자리" to true, data().packs.single().run { text to done })
    }

    @Test
    fun skippedStopsAreNotCounted() {
        val id = keep(Course(Outing(date = Days.plus(today, -1)), listOf(Stop(name = "공원"), Stop(name = "빵집"))))
        open()
        tap("기록 남기기")
        waitFor("어땠어요?")
        rule.onAllNodesWithText("안 감").onLast().performClick()
        tap("저장")
        wait("기록되기를") { data().outings.single().done }
        assertEquals(listOf("공원"), data().stops.map { it.name })
        assertEquals(id, data().outings.single().id)
    }

    @Test
    fun confirmingARestoreKeepsItsPhotos() {
        val photo = app.store.importStream(byteArrayOf(1, 2, 3).inputStream()).name
        val course = Course(Outing(date = Days.plus(today, -1), done = true, photo = photo), listOf(Stop(name = "공원")))
        keep(course)
        val file = java.io.File(app.cacheDir, "b.zip").apply { outputStream().use { com.jeiel85.daddyweekend.data.BackupZip.write(it, data(), app.store, 1) } }
        runBlocking { app.repository.replaceAll(WeekendData()) }
        open()
        // 어느 쪽이 먼저 잠금을 얻느냐에 달린 일이라, 되살리기가 기다리는 사이에 취소가 끼어들게 한다.
        runBlocking { app.photoLock.lock() }
        scenario!!.onActivity { ViewModelProvider(it)[com.jeiel85.daddyweekend.viewmodel.WeekendViewModel::class.java].restoreRequest.value = app.files.open(android.net.Uri.fromFile(file)) }
        tap("되살리기")
        val folder = java.io.File(app.cacheDir, "restore")
        rule.waitForIdle()
        assertTrue("확인한 뒤에는 풀어 둔 파일이 남아 있다", folder.isDirectory)
        app.photoLock.unlock()
        wait("되살아나기를") { data().photos.isNotEmpty() }
        assertTrue(app.store.file(data().photos.single()).isFile)
    }

    @Test
    fun writeAChild() {
        open()
        tap("더보기")
        tap("아이")
        waitFor("이름과 생일을")
        type("이름", "하은")
        type("생일", "220320")
        tap("더하기")
        wait("적히기를") { data().children.isNotEmpty() }
        assertEquals("하은" to "2022-03-20", data().children.single().run { name to birth })
    }
}
