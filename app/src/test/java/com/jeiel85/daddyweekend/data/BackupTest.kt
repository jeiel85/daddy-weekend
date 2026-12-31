package com.jeiel85.daddyweekend.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.jeiel85.daddyweekend.domain.BackupFormatException
import com.jeiel85.daddyweekend.domain.BackupJson
import com.jeiel85.daddyweekend.ui.Samples
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class BackupTest {
    private val cache = ApplicationProvider.getApplicationContext<Application>().cacheDir
    private val store = PhotoFileStore(File(cache, "photos"))
    private fun folder() = File(cache, "out${System.nanoTime()}").apply { mkdirs() }

    private fun zip(data: WeekendData) = ByteArrayOutputStream().also { missing = BackupZip.write(it, data, store, 1) }.toByteArray()
    private var missing = 0

    @Test
    fun carriesEverythingWithPhotos() {
        val name = store.importStream(byteArrayOf(1, 2, 3).inputStream()).name
        val data = Samples.data.copy(outings = Samples.data.outings.map { it.copy(photo = if (it.id == 20L) name else "") })
        val out = folder()
        assertEquals(data, BackupZip.read(zip(data).inputStream(), out))
        assertEquals(0, missing)
        assertArrayEquals(byteArrayOf(1, 2, 3), File(out, name).readBytes())
    }

    @Test
    fun aLostPhotoDoesNotSpoilTheBackup() {
        val back = BackupZip.read(zip(Samples.data).inputStream(), folder())
        assertEquals(2, missing)
        assertEquals(emptyList<String>(), back.photos)
        assertEquals(Samples.data.stops, back.stops)
    }

    @Test
    fun refusesBrokenFiles() {
        fun refuse(bytes: ByteArray) { assertThrows(BackupFormatException::class.java) { BackupZip.read(bytes.inputStream(), folder()) } }
        val good = zip(Samples.data)
        refuse(byteArrayOf()); refuse("글".toByteArray()); refuse(good.copyOf(good.size / 3))
        fun json(change: (String) -> String) { assertThrows(BackupFormatException::class.java) { BackupJson.read(change(BackupJson.write(Samples.data, 1))) } }
        json { it.replace("\"app\":\"daddyweekend\"", "\"app\":\"other\"") }
        json { it.replace("\"version\":1", "\"version\":2") }
        json { it.replace("2027-05-15", "2027-05-35") }
        json { it.replace("park.jpg", "../park.jpg") }
        json { it.replace("\"outingId\":1,", "\"outingId\":999,") }
    }

    @Test
    fun writesOnlyIntoTheFolder() {
        val bytes = ByteArrayOutputStream().also { out ->
            ZipOutputStream(out).use { zip ->
                zip.putNextEntry(ZipEntry("weekend.json")); zip.write(BackupJson.write(WeekendData(), 1).toByteArray()); zip.closeEntry()
                zip.putNextEntry(ZipEntry("photos/../../evil.jpg")); zip.write(1); zip.closeEntry()
            }
        }.toByteArray()
        val out = folder()
        BackupZip.read(bytes.inputStream(), out)
        assertTrue(out.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun cleaningKeepsUsedAndFreshPhotos() {
        store.deleteAll()
        val (used, old, fresh) = List(3) { store.importStream(byteArrayOf(1).inputStream()) }
        old.setLastModified(1000)
        assertEquals(1, store.deleteUnused(setOf(used.name), before = 2000))
        assertEquals(listOf(true, false, true), listOf(used, old, fresh).map { it.exists() })
    }
}
