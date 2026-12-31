package com.jeiel85.daddyweekend.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jeiel85.daddyweekend.WeekendApp
import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.OpenedBackup
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.PhotoImages
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.Settings
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.domain.BackupFormatException
import com.jeiel85.daddyweekend.domain.Course
import com.jeiel85.daddyweekend.domain.Days
import com.jeiel85.daddyweekend.domain.Weekend
import com.jeiel85.daddyweekend.ui.components.FilePhotoLoader
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class WeekendViewModel(application: Application) : AndroidViewModel(application), WeekendActions {
    private val app = application as WeekendApp
    private val repository = app.repository
    private val clock = MutableStateFlow(read())

    /** 처음 읽는 동안은 null이다. 빈 기록과 구별해 첫 화면이 깜빡이지 않게 한다. */
    val weekend: StateFlow<Weekend?> = combine(repository.data, clock) { data, (today, now) -> Weekend(data, today, now) }
        .flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val settings: StateFlow<Settings> = app.settings.settings
    val photos = FilePhotoLoader(app.store)

    private val noticeChannel = Channel<Notice>(Channel.BUFFERED)
    val notices = noticeChannel.receiveAsFlow()
    val restoreRequest = MutableStateFlow<OpenedBackup?>(null)
    val request = MutableStateFlow<Request?>(null)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                app.photoLock.withLock {
                    app.files.discard()
                    app.store.cleanupTempFiles()
                    app.store.deleteUnused(repository.snapshot().photos.toSet(), System.currentTimeMillis() - KEEP_UNUSED)
                }
                app.syncOutside()
            }.onFailure { Log.e(TAG, "앱을 여는 정리를 마치지 못함", it) }
        }
    }

    private fun read(): Pair<String, Int> = System.currentTimeMillis().let { Days.ofMillis(it) to Days.minuteOf(it) }

    /** 화면을 보는 동안 시각을 맞춘다. */
    fun refresh() { clock.value = read() }

    private fun work(failure: String, onFailure: () -> Unit = {}, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, failure, e)
                noticeChannel.send(Notice(if (e is BackupFormatException) e.message.orEmpty() else failure))
                onFailure()
            } catch (e: OutOfMemoryError) {
                // 아주 큰 사진을 고르면 메모리가 모자랄 수 있다. 앱을 죽이지 않고 알린다.
                Log.e(TAG, failure, e)
                noticeChannel.send(Notice("사진이 너무 커서 처리하지 못했어요"))
                onFailure()
            }
        }
    }

    /** 기록을 바꾸는 일. 끝나면 알림과 위젯을 맞춘다. */
    private fun write(failure: String = "저장하지 못했어요", onFailure: () -> Unit = {}, block: suspend () -> Unit) = work(failure, onFailure) {
        block()
        withContext(Dispatchers.IO) { app.changed() }
    }

    private suspend fun say(text: String, undo: (() -> Unit)? = null) = noticeChannel.send(Notice(text, undo))
    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    override fun save(child: Child, done: () -> Unit) = write { repository.save(child); done() }

    override fun delete(child: Child) = write("지우지 못했어요") {
        repository.delete(child)
        say("${child.name}의 생일을 지웠어요") { write("되돌리지 못했어요") { repository.save(child) } }
    }

    override fun save(place: Place, done: (Long) -> Unit, failed: () -> Unit) = write(onFailure = failed) { done(repository.save(place)) }

    override fun delete(place: Place) = write("지우지 못했어요") {
        repository.delete(place)
        say("'${place.name}' 지웠어요. 다녀온 기록은 남아 있어요") { write("되돌리지 못했어요") { repository.save(place) } }
    }

    override fun save(course: Course, done: (Long) -> Unit, failed: () -> Unit) = write(onFailure = failed) { done(repository.save(course)) }

    override fun delete(course: Course) = write("지우지 못했어요") {
        repository.delete(course)
        say("코스를 지웠어요") { write("되돌리지 못했어요") { repository.save(course) } }
    }

    override fun leaveHome(course: Course) = write {
        refresh()
        repository.start(course.outing.id, true, clock.value.second)
        say("지금 나선 것으로 시간표를 맞췄어요") { write("되돌리지 못했어요") { repository.start(course.outing.id, false, course.outing.start) } }
    }

    override fun finish(stop: Stop) = write {
        refresh()
        repository.leave(stop, clock.value.second)
        say("남은 시간표를 지금부터 다시 셌어요") { write("되돌리지 못했어요") { repository.leave(stop, -1) } }
    }

    override fun check(pack: Pack, done: Boolean) = write { repository.check(pack, done) }

    override fun addPhoto(uri: Uri, done: (String) -> Unit) = work("사진을 읽지 못했어요") {
        val name = io { PhotoImages.clean(app.files.read(uri)).let { bytes -> app.photoLock.withLock { app.store.importStream(bytes.inputStream()).name } } }
        done(name)
    }

    override fun createBackup(uri: Uri) = work("백업하지 못했어요. 저장할 자리가 넉넉한지 봐 주세요") {
        val now = System.currentTimeMillis()
        val missing = io { app.photoLock.withLock { app.files.writeBackup(uri, repository.snapshot(), now) } }
        app.settings.update { it.copy(lastBackupAt = now) }
        say(if (missing == 0) "백업했어요" else "백업했어요. 파일이 사라진 사진 ${missing}장은 담지 못했어요")
    }

    override fun openBackup(uri: Uri) = work("백업 파일을 읽지 못했어요") { restoreRequest.value = io { app.photoLock.withLock { app.files.open(uri) } } }

    override fun confirmRestore() {
        val backup = restoreRequest.value ?: return
        restoreRequest.value = null
        write("되살리지 못했어요. 기록은 그대로예요") {
            io {
                app.photoLock.withLock {
                    // 새 사진을 먼저 들여놓고 기록을 바꾼 다음 옛 사진을 지운다. 중간에 실패해도 지금 기록은 온전하다.
                    val before = repository.snapshot()
                    try {
                        repository.replaceAll(app.files.adopt(backup))
                    } catch (e: Exception) {
                        app.store.deleteUnused(before.photos.toSet())
                        throw e
                    } finally {
                        app.files.discard()
                    }
                    app.store.deleteUnused(repository.snapshot().photos.toSet())
                }
            }
            say("코스 ${backup.data.outings.size}개와 갈 곳 ${backup.data.places.size}곳을 되살렸어요")
        }
    }

    override fun cancelRestore() {
        // 확인을 눌러 닫힌 창도 이것을 부른다. 되살리는 중이면 풀어 둔 파일을 지우지 않는다.
        if (restoreRequest.value == null) return
        restoreRequest.value = null
        app.scope.launch { app.photoLock.withLock { app.files.discard() } }
    }

    override fun clearAll() = write("지우지 못했어요") {
        io {
            app.photoLock.withLock {
                repository.replaceAll(WeekendData())
                app.store.deleteAll()
            }
        }
        photos.clear()
        say("기록과 사진을 모두 지웠어요")
    }

    override fun updateSettings(change: (Settings) -> Settings) {
        app.settings.update(change)
        work("설정을 바꾸지 못했어요") { io { app.syncOutside() } }
    }

    override fun notify(text: String) { noticeChannel.trySend(Notice(text)) }

    private companion object {
        const val TAG = "Weekend"
        const val KEEP_UNUSED = 86_400_000L
    }
}
